# Task 062: Outbox Retention Policy Enforcement

## Status
Completed.

## Goal
Standardize outbox retention cleanup across emitting services.

## Scope
1. Add retention policy configuration per outbox table.
2. Add cleanup job/scripts with dry-run and execute modes.
3. Produce retention report artifacts.

## Acceptance
1. Retention policies are defined for all active emitters.
2. Cleanup runs safely with deterministic reporting.
3. No impact on active event delivery.

## Regression Gate
- `./scripts/check_outbox_backlog.sh --strict --scope all`
