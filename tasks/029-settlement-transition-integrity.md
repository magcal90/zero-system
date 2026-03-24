# Task 029: Settlement Transition Integrity

## Status
Completed.

## Goal
Prevent ambiguous roll-leg settlement transitions and enforce deterministic carry-forward vs payout behavior in settlement processing.

## Scope
- Harden roll-bet transition input rules in settlement ingestion.
- Require explicit leg lifecycle metadata for `ROLL_WIN` bets.
- Add tests to reject ambiguous roll transitions before settlement processing.

## Source Of Truth
1. `tasks/024-mvp-2.0-hardening-slices.md`
2. `settlement-service/settlement-domain/settlement-application-service/src/main/java/com/zero/settlement/domain/application/service/SettlementProcessingService.java`
3. `settlement-service/settlement-domain/settlement-application-service/src/test/java/com/zero/settlement/domain/application/service/SettlementProcessingServiceTest.java`

## Deliverables
- `SettlementProcessingService.recordBet(...)` now enforces:
  - `ROLL_WIN` requires both `legNumber` and `totalLegs` metadata.
  - missing either field fails fast with `IllegalArgumentException`.
- Added settlement tests:
  - `rollBetWithoutLegNumberMetadataIsRejected`
  - `rollBetWithoutTotalLegsMetadataIsRejected`
- Existing roll-leg payout/carry-forward tests remain green, preserving current intended behavior.

## Verification
- Passed:
  - `mvn -pl settlement-service/settlement-domain/settlement-application-service -am -Dtest=SettlementProcessingServiceTest -Dsurefire.failIfNoSpecifiedTests=false test`
  - `./scripts/run_rollbet_runtime_proof.sh` (`[ROLLBET-RUNTIME] SUCCESS`)

## Stop Conditions
- Roll-bet events with missing leg metadata are accepted.
- Intermediate roll legs can be interpreted ambiguously and trigger wallet payout/refund unintentionally.
- Runtime roll-bet progression proof regresses.
