# Task 028: Wallet Exactly-Once Safety

## Status
Completed.

## Goal
Strengthen wallet debit/refund idempotency invariants so retries are replay-safe while preventing semantic drift under duplicate references.

## Scope
- Enforce debit duplicate handling only after account/currency validation.
- Enforce duplicate reference semantic consistency:
  - transaction type must match expected command type
  - amount must match original transaction amount
- Extend wallet application service tests for duplicate mismatch scenarios.

## Source Of Truth
1. `tasks/024-mvp-2.0-hardening-slices.md`
2. `wallet-service/wallet-domain/wallet-application-service/src/main/java/com/zero/wallet/domain/application/service/WalletApplicationService.java`
3. `wallet-service/wallet-domain/wallet-application-service/src/test/java/com/zero/wallet/domain/application/service/WalletApplicationServiceTest.java`

## Deliverables
- `WalletApplicationService` hardening:
  - debit duplicate processing moved after account/currency checks
  - duplicate debit/refund now validated via `assertDuplicateMatches(...)`
  - mismatched duplicate reference amount now rejected
  - duplicate reference type conflict remains explicit and rejected
- New/updated tests:
  - `debitDuplicateReferenceWithDifferentTypeIsRejected`
  - `debitDuplicateReferenceWithDifferentAmountIsRejected`
  - `refundDuplicateReferenceWithDifferentAmountIsRejected`

## Verification
- Passed:
  - `mvn -pl wallet-service/wallet-domain/wallet-application-service -am -Dtest=WalletApplicationServiceTest -Dsurefire.failIfNoSpecifiedTests=false test`
  - `./scripts/run_int001_happy_path.sh` (`[INT-001] SUCCESS`)
- Observed pre-existing unrelated suite issues when attempting wider wallet regression:
  - `WalletCreditRequestedConsumerTest.consumesDebeziumJsonWalletCreditRequest` fails due missing `eventId` in test payload
  - `WalletRestIntegrationTest` fails due `envelopeValidator` bean override collision

## Stop Conditions
- Duplicate delivery mutates wallet balance more than once.
- Duplicate reference with mismatched amount/type is accepted.
- Account/currency validation is bypassed on duplicate debit replay.
