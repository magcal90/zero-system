# Task 057: Wallet-Settlement Reconciliation Job

## Status
Completed.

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

## Delivered
1. Added `scripts/reconcile_settlement_wallet.sh` to reconcile `settlement_service.bet_settlement` against `wallet_service.wallet_transaction`.
2. Added strict mode failure signaling, JSON artifact output, and optional watch/iteration loop for periodic operation.
3. Added inspectable reconciliation rows keyed by `betId`, `ticketId`, `settlementId`, `poolId`, and `raceId` with operator recommendation codes.
4. Fixed `psql` output parsing by enforcing tab-separated fields and aligned settlement query mapping.

## Verification
1. `./scripts/run_int001_happy_path.sh` ✅ (`[INT-001] SUCCESS`)
2. `./scripts/reconcile_settlement_wallet.sh --older-than-minutes 120 --limit 20 --strict --int001` ✅ (`inspected=1 mismatches=0`)
