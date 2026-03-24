# Task 038: Connector Self-Healing Guardrail (Proof Scripts)

## Status
Completed.

## Goal
Reduce flaky proof failures by handling transient Debezium connector task failures in a deterministic, bounded way.

## Scope
- Update runtime proof connector wait logic to:
  - detect `FAILED` connector/task state,
  - attempt exactly one connector restart with failed tasks included,
  - continue waiting for `RUNNING` tasks after restart.
- Keep existing timeout/fail behavior if connector still does not recover.

## Deliverables
1. Guardrail added to:
   - `scripts/run_rollbet_runtime_proof.sh`
   - `scripts/run_rollbet_recovery_proof.sh`
2. Verification evidence for both scripts after guardrail rollout.

## Regression Gate
- `./scripts/run_rollbet_runtime_proof.sh`
- `./scripts/run_rollbet_recovery_proof.sh`
- `./scripts/verify_runtime_mvp.sh`

## Verification Snapshot (2026-03-25)
- Passed:
  - `./scripts/run_rollbet_runtime_proof.sh`
  - `./scripts/run_rollbet_recovery_proof.sh`
  - `./scripts/verify_runtime_mvp.sh`
- Notes:
  - Connector health remained stable in this run; self-healing path is now available when a connector reports `FAILED` task state.
