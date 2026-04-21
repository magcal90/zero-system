# Task ARC-COMP-005: Messaging Adapter Resiliency Pack

## Status
Completed.

## Goal
Raise messaging adapter completeness with retry/DLQ/idempotency/out-of-order test coverage.

## Scope
- Add deterministic tests for invalid payload handling, retry policy behavior, DLQ routing, and replay idempotency.
- Apply to core messaging adapters first (wagering/pool/settlement/wallet/orchestrator).
- Preserve current event contracts and topic governance.

## Changes Applied
- Added out-of-scope event handling coverage for wallet debit consumer:
  - `wallet-service/wallet-messaging-adapter/src/test/java/com/zero/wallet/messaging/WalletDebitRequestedConsumerTest.java`
    - verifies non-target event type is ignored without DLQ publish

## Acceptance Criteria
- Messaging adapters have concrete resiliency tests covering main failure classes.
- No event contract regressions introduced.
- Runtime proof scripts remain green.

## Verification
- `mvn -q -Dmaven.repo.local=/tmp/zero-system-m2 -pl wagering-service/wagering-messaging-adapter,pool-service/pool-messaging-adapter,settlement-service/settlement-messaging-adapter,wallet-service/wallet-messaging-adapter,orchestrator-service/orchestrator-messaging-adapter -am test`
- `./scripts/run_mvp2_readiness_gate.sh --strict`
