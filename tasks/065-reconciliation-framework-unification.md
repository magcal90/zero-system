# Task 065: Reconciliation Framework Unification

## Status
Completed.

## Goal
Standardize reconciliation script contracts and output artifacts.

## Scope
1. Define common CLI conventions (`--strict`, window, scope, output).
2. Align existing reconciliation scripts to shared summary JSON schema.
3. Document operator usage.

## Acceptance
1. Reconciliation scripts share a consistent interface.
2. Summary artifacts are machine-readable and comparable.
3. Strict mode exits are consistent.

## Regression Gate
- `./scripts/reconcile_pool_requested_sagas.sh --int001`
- `./scripts/reconcile_settlement_wallet.sh --older-than-minutes 240 --limit 200 --strict`
