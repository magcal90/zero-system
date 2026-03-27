# Task 094: Roll-Bet Reinvestment Command Flow Hardening

## Status
Completed on 2026-03-26 (status reconciled on 2026-03-27).

## Goal
Harden orchestrator-driven reinvestment command flow across leg boundaries.

## Scope
1. Validate command payload completeness for next-leg placement.
2. Make reinvestment command dispatch idempotent and traceable.
3. Ensure rollback/abort behavior is deterministic when downstream rejects.

## Acceptance
1. Next-leg command is emitted once per valid continuation.
2. Failed continuation is recoverable without double-placement.
3. Trace/evidence ties workflowId, betId, and ticket lineage.

## Regression Gate
- `./scripts/check_rollbet_leg_state_persistence.sh`
- `./scripts/run_rollbet_runtime_proof.sh`
- `./scripts/run_rollbet_recovery_proof.sh`
