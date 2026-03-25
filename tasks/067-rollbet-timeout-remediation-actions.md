# Task 067: Roll-Bet Timeout Remediation Actions

## Status
Completed.

## Goal
Provide explicit operator actions for timed-out roll-bet workflows.

## Scope
1. Define timeout states and allowable actions (retry/abort/manual-forward).
2. Implement guarded remediation commands or script hooks.
3. Capture action audit artifacts.

## Acceptance
1. Timed-out workflows expose actionable remediation paths.
2. Actions are audited and deterministic.
3. No unsafe state transitions are permitted.

## Regression Gate
- `./scripts/run_rollbet_recovery_proof.sh`
