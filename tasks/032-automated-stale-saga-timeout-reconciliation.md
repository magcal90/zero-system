# Task 032: Automated Stale-Saga Timeout Reconciliation (Wagering)

## Status
Completed.

## Goal
Reduce manual intervention for stale `POOL_REQUESTED` wagering sagas by introducing deterministic automated reconciliation markers as the first safe increment.

## Scope
- Add repository/query support for stale `POOL_REQUESTED` saga discovery.
- Add scheduled reconciler that marks stale sagas with deterministic action states:
  - `STALE_POOL_REQUESTED:REPLAY_FIRST`
  - `STALE_POOL_REQUESTED:REFUND_ELIGIBLE`
- Keep first increment non-destructive (`dry-run` default enabled).

## Delivered So Far
1. Added stale-saga query path to wagering saga repository.
2. Added `StalePoolRequestedSagaReconciler` scheduled worker with runtime properties:
   - `wagering.reconciliation.stale-pool-requested.enabled`
   - `wagering.reconciliation.stale-pool-requested.dry-run`
   - `wagering.reconciliation.stale-pool-requested.interval`
   - `wagering.reconciliation.stale-pool-requested.stale-after`
   - `wagering.reconciliation.stale-pool-requested.batch-size`
3. Added deterministic saga marker update (`markStaleReview(...)`) on stale rows.
4. Added guarded non-dry-run path:
   - `REFUND_ELIGIBLE` action triggers `requestTimeoutRefund(...)` via `PlaceBetApplicationService`.
   - `REPLAY_FIRST` action remains non-destructive marker/log update.
5. Added runtime report marker summary to `scripts/reconcile_pool_requested_sagas.sh`.
6. Added focused unit tests for action selection, disabled mode, and non-dry-run refund trigger.
7. Added application-service unit test for `requestTimeoutRefund(...)`.

## Next Increment (to complete task)
- Add optional replay automation hook for `REPLAY_FIRST` once operator-safe replay policy is finalized.
- Run full INT-001 gate and verify no regression in existing compensation paths.

## Regression Gate
- `mvn -pl wagering-service/wagering-application,wagering-service/wagering-domain/wagering-application-service,wagering-service/wagering-dataaccess -am test`
- `./scripts/run_int001_happy_path.sh`

## Latest Verification Snapshot (2026-03-24)
- Focused 032/compensation unit regression passed:
  - `PlaceBetApplicationServiceTest`
  - `StalePoolRequestedSagaReconcilerTest`
- Wagering messaging regression fixed in test fixture (`WalletDebitAcknowledgedConsumerTest` JSON outbox payload now includes mandatory `eventId`), and test passes.
- INT-001 runtime gate passed:
  - Script: `./scripts/run_int001_happy_path.sh`
  - Outcome: `SUCCESS`
  - Evidence artifacts:
    - `/tmp/int001-wallet.json`
    - `/tmp/int001-settlement.json`
  - Runtime IDs from proof run:
    - `raceId=475753c4-d5ba-4bbe-8680-1f6cb6fed700`
    - `poolId=85d73faf-c4bb-41b0-8e1b-34c89cdcc7af`
    - `accountId=acct-int001-1`
