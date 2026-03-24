# Task 035: Settlement/Wallet Boundary Idempotency and Ordering

## Status
Completed.

## Goal
Strengthen settlement-to-wallet command safety under duplicate and out-of-order delivery.

## Scope
- Harden settlement wallet-command emission keys and dedupe expectations.
- Add mismatch/out-of-order rejection paths with traceable reason tags.
- Expand tests for duplicate replay and ordering edge cases.

## Deliverables
- Settlement wallet command idempotency key hardened:
  - deterministic `requestId` now includes `accountId` and `currency` in addition to settlement/bet/reason/amount.
- Wallet credit duplicate semantics tightened:
  - duplicate credit requests now require matching amount.
  - duplicate reference type conflicts remain explicit failures.
- Settlement-to-wallet rejection diagnostics made deterministic:
  - wallet credit consumer routes rejected settlement credit commands to DLQ with stable reason tags:
    - `WALLET_NOT_FOUND`
    - `ACCOUNT_MISMATCH`
    - `OUT_OF_ORDER_REFERENCE_CONFLICT`
    - `MISMATCH_REFERENCE_AMOUNT`
    - fallback `VALIDATION_ERROR`/`PROCESSING_ERROR`/`SYSTEM_ERROR`
- Test coverage expanded:
  - `WalletApplicationServiceTest` credit duplicate mismatch/type scenarios.
  - `WalletCreditRequestedConsumerTest` reason-tag routing for validation/not-found/mismatch/system paths.
  - `OutboxPublishingWalletSettlementGatewayTest` requestId differentiation by account identity.

## Acceptance
- Duplicate settlement progression cannot produce duplicate wallet side effects.
- Ordering violations are rejected/deferred with deterministic diagnostics.

## Regression Gate
- `mvn -pl settlement-service,wallet-service -am test`
- `./scripts/run_rollbet_runtime_proof.sh`
- `./scripts/run_int001_happy_path.sh`
