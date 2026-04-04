#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

GATE_RUN_ID="${GATE_RUN_ID:-$(date -u +%Y%m%dT%H%M%SZ)}"
GATE_STARTED_EPOCH="$(date +%s)"
OBSERVABILITY_OUT_DIR="${OBSERVABILITY_OUT_DIR:-/tmp/mvp-observability-${GATE_RUN_ID}}"

LOCK_FILE="/tmp/zero-mvp2-readiness.lock"
LOCK_STALE_SECONDS="${LOCK_STALE_SECONDS:-21600}"
if command -v flock >/dev/null 2>&1; then
  exec 9>"$LOCK_FILE"
  if ! flock -n 9; then
    echo "Another readiness gate run is active. Wait for it to finish, then rerun." >&2
    exit 1
  fi
  printf '%s\n' "$$" 1>&9
  trap 'rm -f "$LOCK_FILE"' EXIT
else
  now_epoch="$(date +%s)"
  if [[ -f "$LOCK_FILE" ]]; then
    existing_pid="$(cat "$LOCK_FILE" 2>/dev/null || true)"
    file_mtime="$(stat -c %Y "$LOCK_FILE" 2>/dev/null || echo 0)"
    file_age=$((now_epoch - file_mtime))
    if [[ -n "$existing_pid" ]] && kill -0 "$existing_pid" >/dev/null 2>&1; then
      echo "Another readiness gate run is active (pid=${existing_pid}). Wait for it to finish, then rerun." >&2
      exit 1
    fi
    if (( file_age >= LOCK_STALE_SECONDS )); then
      echo "Removing stale readiness lock: ${LOCK_FILE} (age=${file_age}s, pid=${existing_pid:-unknown})" >&2
      rm -f "$LOCK_FILE"
    else
      echo "Readiness lock exists without active pid but is not stale yet (age=${file_age}s, threshold=${LOCK_STALE_SECONDS}s)." >&2
      echo "Wait or remove ${LOCK_FILE} manually if you are sure no run is active." >&2
      exit 1
    fi
  fi
  printf '%s\n' "$$" >"$LOCK_FILE"
  trap 'rm -f "$LOCK_FILE"' EXIT
fi

POLICY_MODE="warn"
EVENTINFO_FRESHNESS_THRESHOLD_WARN="${EVENTINFO_FRESHNESS_THRESHOLD_WARN:-180}"
EVENTINFO_FRESHNESS_THRESHOLD_STRICT="${EVENTINFO_FRESHNESS_THRESHOLD_STRICT:-240}"

usage() {
  cat <<'EOF'
Usage: ./scripts/run_mvp2_readiness_gate.sh [--warn-only|--strict]

Policy mode applies to:
  - check_outbox_backlog.sh
  - check_consumer_lag_slo.sh
Phase-scoped enforcement:
  - INT-001 phase uses scope=int001
  - Roll-bet phase uses scope=rollbet
  - Scope=all is intentionally not used in post-reset phases
EOF
}

check_docker_daemon() {
  local timeout_sec="${MVP2_DOCKER_READY_TIMEOUT_SEC:-20}"
  local start_ts
  local now_ts
  local elapsed
  start_ts="$(date +%s)"
  while true; do
    if docker info >/dev/null 2>&1; then
      return 0
    fi
    now_ts="$(date +%s)"
    elapsed=$((now_ts - start_ts))
    if (( elapsed >= timeout_sec )); then
      echo "Docker daemon is not reachable (timeout=${timeout_sec}s)." >&2
      echo "Ensure Docker is running and current user has Docker socket access, then rerun." >&2
      return 1
    fi
    sleep 1
  done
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

check_docker_daemon

step() {
  printf '\n=== %s ===\n' "$1"
}

step "Core Runtime Verification"
./scripts/verify_runtime_mvp.sh

step "Identity Compatibility Window Check"
if [[ "$POLICY_MODE" == "strict" ]]; then
  ./scripts/check_id_compat_window.sh --strict
else
  ./scripts/check_id_compat_window.sh
fi

step "Orchestrator Identity Policy Lock Check"
./scripts/check_orchestrator_identity_policy.sh
if [[ "$POLICY_MODE" == "strict" ]]; then
  ./scripts/check_identity_policy_drift.sh --strict
else
  ./scripts/check_identity_policy_drift.sh --warn-only
fi

step "Outbox Backlog Health (INT001 Scope)"
if [[ "$POLICY_MODE" == "strict" ]]; then
  ./scripts/check_outbox_backlog.sh --strict --scope int001
else
  ./scripts/check_outbox_backlog.sh --warn-only --scope int001
fi

step "Consumer Lag SLO (INT001 Scope)"
if [[ "$POLICY_MODE" == "strict" ]]; then
  ./scripts/check_consumer_lag_slo.sh --strict --scope int001
else
  ./scripts/check_consumer_lag_slo.sh --warn-only --scope int001
fi

step "Event-Info Projection Freshness"
if [[ "$POLICY_MODE" == "strict" ]]; then
  ./scripts/check_eventinfo_projection_freshness.sh --threshold-seconds "${EVENTINFO_FRESHNESS_THRESHOLD_STRICT}"
else
  ./scripts/check_eventinfo_projection_freshness.sh --warn-only --threshold-seconds "${EVENTINFO_FRESHNESS_THRESHOLD_WARN}"
fi

step "Event-Info Replay Rebuild Proof"
./scripts/run_eventinfo_rebuild_proof.sh --report /tmp/event-info-rebuild-proof.json

step "Settlement-Wallet Reconciliation (Strict)"
./scripts/reconcile_settlement_wallet.sh --older-than-minutes 240 --limit 200 --strict

step "Roll-Bet Runtime Proof"
./scripts/run_rollbet_runtime_proof.sh

step "Roll-Bet Recovery Proof"
./scripts/run_rollbet_recovery_proof.sh

step "Outbox Backlog Health (RollBet Scope)"
if [[ "$POLICY_MODE" == "strict" ]]; then
  ./scripts/check_outbox_backlog.sh --strict --scope rollbet
else
  ./scripts/check_outbox_backlog.sh --warn-only --scope rollbet
fi

step "Consumer Lag SLO (RollBet Scope)"
if [[ "$POLICY_MODE" == "strict" ]]; then
  ./scripts/check_consumer_lag_slo.sh --strict --scope rollbet
else
  ./scripts/check_consumer_lag_slo.sh --warn-only --scope rollbet
fi

step "Duplicate Replay Proof"
./scripts/run_duplicate_replay_proof.sh

step "Out-of-Order Proof"
./scripts/run_out_of_order_leg_proof.sh

step "Roll-Bet Chaos Matrix V3"
./scripts/run_rollbet_chaos_matrix_v3.sh

step "DLQ Replay Certification"
./scripts/run_dlq_replay_certification.sh

step "Stale Saga Reconciliation"
./scripts/reconcile_pool_requested_sagas.sh --int001

step "OpenAPI Consumer Smoke Pack"
if [[ "$POLICY_MODE" == "strict" ]]; then
  ./scripts/run_openapi_consumer_smoke_pack.sh --strict
else
  ./scripts/run_openapi_consumer_smoke_pack.sh --warn-only
fi

step "Demo Observability Stack (Bounded)"
./scripts/run_demo_observability_stack.sh --int001 --out-dir "${OBSERVABILITY_OUT_DIR}"

step "Evidence Bundle"
EVIDENCE_SINCE_EPOCH="${GATE_STARTED_EPOCH}" \
OBSERVABILITY_OUTPUT_DIR="${OBSERVABILITY_OUT_DIR}" \
./scripts/build_mvp2_evidence_bundle.sh

printf '\nMVP 2.0 readiness gate completed.\n'
