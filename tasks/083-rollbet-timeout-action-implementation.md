# Task 083: Roll-Bet Timeout Action Implementation

## Status
Completed.

## Goal
Implement actionable timeout remediation commands in orchestrator beyond dry-run tooling.

## Scope
1. Add orchestrator-supported timeout actions (retry/abort/manual-forward).
2. Validate state transitions and authorization constraints.
3. Add audit trail for all remediation actions.

## Acceptance
1. Timeout actions execute and mutate workflow state safely.
2. Invalid actions are rejected with explicit reasons.
3. All actions are auditable.

## Regression Gate
- `./scripts/rollbet_timeout_actions.sh`
- `./scripts/run_rollbet_recovery_proof.sh`
