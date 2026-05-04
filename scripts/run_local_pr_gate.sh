#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

BASE_REF="${BASE_REF:-HEAD~1}"
WITH_RUNTIME=""
MODULE_SET=""
SKIP_MODULE_VERIFY=0

usage() {
  cat <<USAGE
Usage: ./scripts/run_local_pr_gate.sh [options]

Options:
  --base-ref <ref>         Base ref for docs/contract drift checks and changed-path routing (default: HEAD~1)
  --module-set <csv>       Explicit module verification set. Supported keys:
                           wagering,wallet,pool,settlement,event,event-info,orchestrator,flat,infra
  --skip-module-verify     Skip module-verification stage
  --with-runtime <mode>    Run readiness gate at end: strict|warn-only
  -h, --help               Show this help
USAGE
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --base-ref)
      BASE_REF="$2"
      shift 2
      ;;
    --module-set)
      MODULE_SET="$2"
      shift 2
      ;;
    --skip-module-verify)
      SKIP_MODULE_VERIFY=1
      shift
      ;;
    --with-runtime)
      WITH_RUNTIME="$2"
      shift 2
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      echo "[local-pr-gate] unknown argument: $1" >&2
      usage
      exit 1
      ;;
  esac
done

run_phase() {
  local name="$1"
  shift
  echo
  echo "=== ${name} ==="
  "$@"
  echo "[local-pr-gate][PASS] ${name}"
}

join_by_comma() {
  local IFS=,
  echo "$*"
}

collect_changed_modules() {
  local changed
  changed="$({
    git diff --name-only "${BASE_REF}...HEAD" || true
    git diff --name-only || true
    git diff --name-only --cached || true
  } | sort -u)"

  local keys=()

  if grep -qE '^wagering-service/' <<<"$changed"; then keys+=("wagering"); fi
  if grep -qE '^wallet-service/' <<<"$changed"; then keys+=("wallet"); fi
  if grep -qE '^pool-service/' <<<"$changed"; then keys+=("pool"); fi
  if grep -qE '^(settlement-service|dividend-service)/' <<<"$changed"; then keys+=("settlement"); fi
  if grep -qE '^(event-service|notification-service)/' <<<"$changed"; then keys+=("event"); fi
  if grep -qE '^event-info-service/' <<<"$changed"; then keys+=("event-info"); fi
  if grep -qE '^orchestrator-service/' <<<"$changed"; then keys+=("orchestrator"); fi
  if grep -qE '^online-sale-service/' <<<"$changed"; then keys+=("flat"); fi
  if grep -qE '^(infrastructure|platform|common|common-proto|scripts|tests)/|^docker-compose.*\.yml$|^\.github/workflows/|^pom\.xml$|.*/pom\.xml$' <<<"$changed"; then keys+=("infra"); fi

  if [[ ${#keys[@]} -eq 0 ]]; then
    echo ""
    return
  fi

  # unique in stable order
  local unique=()
  local k
  for k in "${keys[@]}"; do
    if [[ ! " ${unique[*]} " =~ [[:space:]]${k}[[:space:]] ]]; then
      unique+=("$k")
    fi
  done

  join_by_comma "${unique[@]}"
}

run_module_verify_key() {
  local key="$1"
  case "$key" in
    wagering)
      mvn -q -B -ntp -pl wagering-service -am verify -DskipITs
      ;;
    wallet)
      mvn -q -B -ntp -pl wallet-service -am verify -DskipITs
      ;;
    pool)
      mvn -q -B -ntp -pl pool-service -am verify -DskipITs
      ;;
    settlement)
      mvn -q -B -ntp -pl settlement-service,dividend-service -am verify -DskipITs
      ;;
    event)
      mvn -q -B -ntp -pl event-service,notification-service -am verify -DskipITs
      ;;
    event-info)
      mvn -q -B -ntp -pl event-info-service -am verify -DskipITs
      ;;
    orchestrator)
      mvn -q -B -ntp -pl orchestrator-service -am verify -DskipITs
      ;;
    flat)
      mvn -q -B -ntp -pl online-sale-service -am test-compile -DskipTests
      ;;
    infra)
      mvn -q -B -ntp -pl infrastructure,platform,common,common-proto -am test-compile -DskipTests
      ;;
    *)
      echo "[local-pr-gate] unsupported module-set key: ${key}" >&2
      exit 1
      ;;
  esac
}

run_phase "PR build-fast equivalent" mvn -q -B -ntp -DskipTests -DskipITs test-compile
run_phase "PR unit-tests equivalent" mvn -q -B -ntp -pl tests/unit-tests -am test -DskipITs
run_phase "PR architecture/enforcer equivalent" ./scripts/run_architecture_enforcement_gate.sh
run_phase "PR docs/contracts/spec equivalent" ./scripts/verify-docs.sh "${BASE_REF}"
run_phase "Structured logging contract" ./scripts/check_structured_logging_contract.sh
run_phase "Metrics label cardinality guard" ./scripts/check_metrics_label_cardinality.sh
run_phase "Observability query pack consistency" ./scripts/check_observability_query_pack_consistency.sh
run_phase "Runtime signal SLO baseline lock" ./scripts/check_runtime_signal_slo_baseline.sh
run_phase "No synthetic settlement fixtures guard" ./scripts/check_no_synthetic_settlement_fixtures.sh
run_phase "Contract tests" ./scripts/run_contract_tests.sh

if [[ "$SKIP_MODULE_VERIFY" -eq 0 ]]; then
  if [[ -z "$MODULE_SET" ]]; then
    MODULE_SET="$(collect_changed_modules)"
    if [[ -z "$MODULE_SET" ]]; then
      echo
      echo "[local-pr-gate] No changed module families detected; skipping module verification stage."
    fi
  fi

  if [[ -n "$MODULE_SET" ]]; then
    IFS=',' read -r -a keys <<<"$MODULE_SET"
    for key in "${keys[@]}"; do
      run_phase "Module verification (${key})" run_module_verify_key "$key"
    done
  fi
fi

if [[ -n "$WITH_RUNTIME" ]]; then
  case "$WITH_RUNTIME" in
    strict)
      run_phase "Runtime readiness gate (strict)" ./scripts/run_mvp2_readiness_gate.sh --strict
      ;;
    warn-only)
      run_phase "Runtime readiness gate (warn-only)" ./scripts/run_mvp2_readiness_gate.sh --warn-only
      ;;
    *)
      echo "[local-pr-gate] --with-runtime must be strict|warn-only" >&2
      exit 1
      ;;
  esac
fi

echo
echo "[local-pr-gate] PASS"
