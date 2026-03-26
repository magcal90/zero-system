# Task 081: Outbox Retention Execution per Service

## Status
Completed.

## Goal
Replace audit-only outbox retention checks with executable per-service retention jobs.

## Scope
1. Implement retention execution for each active outbox table.
2. Add dry-run and execute modes with deterministic reporting.
3. Ensure retention jobs are safe and bounded.

## Acceptance
1. Each active emitter has an executable retention path.
2. Retention output reports deleted/retained counts by service.
3. No impact on active event publication.

## Regression Gate
- `./scripts/check_outbox_retention_policy.sh`
