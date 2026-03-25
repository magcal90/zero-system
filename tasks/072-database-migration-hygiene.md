# Task 072: Database Migration Hygiene

## Status
Completed.

## Goal
Improve DB migration consistency and drift detection across services.

## Scope
1. Audit migration strategy and baseline state per service DB.
2. Add migration drift checks to CI/runtime validation.
3. Document migration ownership and rollout rules.

## Acceptance
1. Migration drift is detectable before runtime proofs.
2. Service DB schemas are reproducible from migration source.
3. Documentation is clear for recovery/reset operations.

## Regression Gate
- `./scripts/run_int001_happy_path.sh`
