#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

WARN_LAG="${CONSUMER_LAG_WARN:-100}"
FAIL_LAG="${CONSUMER_LAG_FAIL:-1000}"
POLICY_MODE="${CONSUMER_LAG_POLICY_MODE:-warn}"
SCOPE="${CONSUMER_LAG_SCOPE:-int001}"

usage() {
  cat <<'EOF'
Usage: ./scripts/check_consumer_lag_slo.sh [--warn-only|--strict] [--scope int001|rollbet|all]

Policy modes:
  --warn-only (default)  Missing consumer group is warning-only
  --strict               Missing consumer group is treated as failure
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --warn-only)
      POLICY_MODE="warn"
      shift
      ;;
    --strict)
      POLICY_MODE="strict"
      shift
      ;;
    --scope)
      [[ $# -ge 2 ]] || { echo "Missing value for --scope" >&2; exit 1; }
      SCOPE="$2"
      shift 2
      ;;
    --help|-h)
      usage
      exit 0
      ;;
    *)
      echo "Unknown argument: $1" >&2
      usage >&2
      exit 1
      ;;
  esac
done

case "$SCOPE" in
  int001|rollbet|all) ;;
  *)
    echo "Unsupported scope: $SCOPE" >&2
    exit 1
    ;;
esac

if docker compose version >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker-compose)
else
  echo "Missing required command: docker compose or docker-compose" >&2
  exit 1
fi

compose() {
  "${DOCKER_COMPOSE[@]}" "$@"
}

int001_groups=(
  "pool-register-requested"
  "pool-bet-placed"
  "pool-race-closed"
  "pool-wallet-debited"
  "wallet-debit-requests"
  "wallet-credit-requests"
  "settlement-bet-placed"
  "settlement-bet-registered"
  "settlement-dividend-declared"
  "dividend-race-results"
  "dividend-pool-snapshots"
  "wagering-place-bet"
  "wagering-bet-registered"
  "wagering-wallet-debit-acks"
  "wagering-wallet-debit-failed"
  "wagering-pool-activated"
  "wagering-pool-cancelled"
  "wagering-race-closed"
)

rollbet_groups=(
  "orchestrator-service"
  "wagering-roll-bet-continued"
)

if [[ "$SCOPE" == "int001" ]]; then
  groups=("${int001_groups[@]}")
elif [[ "$SCOPE" == "rollbet" ]]; then
  groups=("${rollbet_groups[@]}")
else
  groups=("${int001_groups[@]}" "${rollbet_groups[@]}")
fi

echo "=== Consumer Lag SLO ==="
echo "Thresholds: warn>=${WARN_LAG}, fail>=${FAIL_LAG}"
echo "Policy mode: ${POLICY_MODE}"
echo "Scope: ${SCOPE}"

failures=0
warnings=0

for group in "${groups[@]}"; do
  output="$(compose exec -T kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group "$group" 2>/dev/null || true)"
  if [[ -z "$output" || "$output" == *"does not exist"* ]]; then
    if [[ "$POLICY_MODE" == "strict" ]]; then
      echo "[FAIL] group=${group} missing"
      failures=1
    else
      echo "[WARN] group=${group} missing; skipping"
      warnings=1
    fi
    continue
  fi
  max_lag="$(printf '%s\n' "$output" | awk 'NR>1 && $0 !~ /TOPIC/ {if ($(NF) ~ /^[0-9]+$/ && $(NF) > max) max=$(NF)} END {print max+0}')"
  if (( max_lag >= FAIL_LAG )); then
    echo "[FAIL] group=${group} maxLag=${max_lag}"
    failures=1
  elif (( max_lag >= WARN_LAG )); then
    echo "[WARN] group=${group} maxLag=${max_lag}"
    warnings=1
  else
    echo "[PASS] group=${group} maxLag=${max_lag}"
  fi
done

if (( failures == 1 )); then
  exit 1
fi
if (( warnings == 1 )); then
  exit 0
fi

echo "[PASS] Consumer lag SLO checks passed."
