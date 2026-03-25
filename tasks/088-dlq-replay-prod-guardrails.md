# Task 088: DLQ Replay Production Guardrails

## Status
Completed.

## Goal
Add stronger production safeguards for DLQ replay execution.

## Scope
1. Require explicit approval token/flag for production replay mode.
2. Add stricter validation of replay target and scope.
3. Extend audit records for production replay intent/execution.

## Acceptance
1. Production replay cannot run without explicit guarded authorization.
2. Replay scope/target validation prevents accidental misuse.
3. Audit logs capture operator intent and action details.

## Regression Gate
- `./scripts/dlq_replay_preview.sh`
- `./scripts/run_dlq_replay_certification.sh`
