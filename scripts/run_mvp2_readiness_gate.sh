#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

POLICY_MODE="warn"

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

step() {
  printf '\n=== %s ===\n' "$1"
}

step "Core Runtime Verification"
./scripts/verify_runtime_mvp.sh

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

step "DLQ Replay Certification"
./scripts/run_dlq_replay_certification.sh

step "Stale Saga Reconciliation"
./scripts/reconcile_pool_requested_sagas.sh --int001

step "Evidence Bundle"
./scripts/build_mvp2_evidence_bundle.sh

printf '\nMVP 2.0 readiness gate completed.\n'
