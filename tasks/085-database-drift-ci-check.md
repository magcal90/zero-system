# Task 085: Database Drift CI Check

## Status
Completed.

## Goal
Add schema drift detection in CI against clean database bootstraps.

## Scope
1. Define schema snapshot/diff process per service DB.
2. Run drift checks in CI for migration integrity.
3. Surface drift results in a machine-readable report.

## Acceptance
1. CI fails when schema drift is detected.
2. Drift reports identify service/database source.
3. Migration reproducibility is improved.

## Regression Gate
- `./scripts/check_db_migration_hygiene.sh`
