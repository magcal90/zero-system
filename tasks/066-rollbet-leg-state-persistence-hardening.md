# Task 066: Roll-Bet Leg-State Persistence Hardening

## Status
Completed.

## Goal
Persist roll-bet per-leg progression state to guarantee restart-safe orchestration.

## Scope
1. Persist leg progression and expected next-leg metadata.
2. Rehydrate state on restart and continue deterministically.
3. Add tests for multi-leg progression continuity.

## Acceptance
1. Restart during roll-bet does not lose leg progression state.
2. Next-leg command generation uses persisted state only.
3. Multi-leg workflows complete correctly.

## Regression Gate
- `./scripts/run_rollbet_runtime_proof.sh`
- `./scripts/run_rollbet_recovery_proof.sh`
