# Diagram Findings (Code-Derived)

Generated on 2026-03-14 from code paths in wagering, wallet, pool, dividend, settlement, and orchestrator modules.

## Confirmed Implemented Paths

1. Place bet entrypoints call the same application flow:
- `wagering-service/.../WageringRestController.java`
- `wagering-service/.../WageringGrpcService.java`
- both delegate to `PlaceBetApplicationService.placeBet(...)`.

2. Place bet emits outbox commands/events via wagering gateway:
- `OutboxPublishingWageringEventGateway` writes:
  - wallet debit/refund commands -> `zero.wallet.cmd.v1`
  - pool registration command -> `zero.pool.cmd.v1`
  - bet/ticket events -> `zero.wagering.evt.v1` / `zero.ticket.evt.v1`.

3. Wallet debit/refund handling is command-consumer driven:
- consumers: `WalletDebitRequestedConsumer`, `WalletRefundRequestedConsumer`, `WalletCreditRequestedConsumer`
- domain service: `WalletApplicationService`
- published wallet events go through wallet outbox gateway (`OutboxPublishingWalletEventGateway`) to `zero.wallet.evt.v1`.

4. Pool registration is triggered by two inputs:
- `PoolRegistrationConsumer` on `zero.pool.cmd.v1`
- `WalletDebitedConsumer` on `zero.wallet.evt.v1`
- both call `PoolRegistrationCoordinator.completeRegistration(...)`.

5. Settlement is driven by `betting.dividend.declared.v1` and projects earlier bet events:
- consumers: `BetPlacedConsumer`, `BetRegisteredConsumer`, `DividendDeclaredConsumer`
- domain service: `SettlementProcessingService`
- emits `betting.bet.settled.v1`, `betting.settlement.completed.v1`, and wallet credit commands through outbox.

6. Dividend declaration path is active:
- `RaceResultConsumer` + `PoolSnapshotConsumer` feed `DividendCalculationService`
- `OutboxPublishingDividendEventGateway` publishes `betting.dividend.declared.v1`.

## Important Behavior Observed

1. `PlaceBetApplicationService.placeBet(...)` dispatches wallet-debit request and publishes pool registration / bet placed before wallet debit confirmation.
- This is explicit in `dispatchWalletDebitRequestAndMarkRequested(...)` followed by `publishPoolAndBetPlaced(...)`.

2. Pool registration idempotency is enforced at coordinator level by terminal-state checks (`REGISTERED` / `REJECTED`), mitigating duplicate triggers from command + wallet-event paths.

3. Refund event naming compatibility is handled in consumers:
- wallet credit/refund consumers accept both dotted and hyphenated event names
  - `account.wallet.credit.requested.v1` and `account.wallet.credit-requested.v1`
  - `account.wallet.refund.requested.v1` and `account.wallet.refund-requested.v1`.

## Roll Bet Orchestration Gaps (Current State)

1. `KafkaWorkflowListener` is implemented and listens to `zero.wagering.evt.v1` for:
- `roll-bet.placed.v1` (canonical)
- `roll-bet-placed` (legacy)

2. No producer for `roll-bet.placed.v1` was found in wagering/pool/settlement/wallet code paths.
- Current start event appears external/manual or not yet wired from domain flow.

3. Workflow progression from settlement events is not yet event-wired.
- `WorkflowService.recordLegSettled(...)` exists, but no Kafka listener consuming a `leg-settled` event was found.
- progression is currently available through REST (`WorkflowController`).

4. Orchestrator outbound events currently bypass outbox/CDC:
- `KafkaWorkflowEventPublisher` uses `KafkaTemplate` direct publish to `zero.orchestrator.evt.v1`.

5. Orchestrator service is not part of active compose MVP runtime:
- present in repository but not included in root `docker-compose.yml` service list.
