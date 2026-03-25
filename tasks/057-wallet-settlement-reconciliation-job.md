# Task 057: Wallet-Settlement Reconciliation Job

## Status
Planned.

## Goal
Add reconciliation to detect and report payout/refund mismatches between settlement outcomes and wallet side effects.

## Scope
1. Implement periodic reconciliation logic for settlement-to-wallet consistency.
2. Generate deterministic mismatch reports/artifacts.
3. Define remediation hooks or operator actions for mismatches.

## Acceptance
1. Reconciliation detects missing or duplicate wallet side effects.
2. Reports are inspectable by bet/workflow/correlation identifiers.
3. No regression in payout/refund happy paths.

## Regression Gate
- `mvn -pl settlement-service,wallet-service -am test`
- `./scripts/run_int001_happy_path.sh`

