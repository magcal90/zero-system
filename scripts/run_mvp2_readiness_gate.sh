#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

step() {
  printf '\n=== %s ===\n' "$1"
}

step "Core Runtime Verification"
./scripts/verify_runtime_mvp.sh

step "Roll-Bet Runtime Proof"
./scripts/run_rollbet_runtime_proof.sh

step "Roll-Bet Recovery Proof"
./scripts/run_rollbet_recovery_proof.sh

step "Outbox Backlog Health"
./scripts/check_outbox_backlog.sh

step "Consumer Lag SLO"
./scripts/check_consumer_lag_slo.sh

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
