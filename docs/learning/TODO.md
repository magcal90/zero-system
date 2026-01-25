### 1. SOW / To‑Do List by Module

- [ ] wallet-service (~60%): enforce Kafka-only mutations and retire POST endpoints conflicting with design (docs/services/WALLET-SERVICE.md:9, wallet-service/wallet-application/src/main/java/com/zero/wallet/application/web/
  WalletRestController.java:43); add /transactions history + pagination to meet read contract (docs/services/WALLET-SERVICE.md:42, wallet-service/wallet-application/src/main/java/com/zero/wallet/application/web/WalletRestController.java:24);
  emit WalletTransactionFailed with DLQ/backoff per ADR (docs/services/WALLET-SERVICE.md:28, wallet-service/wallet-messaging/src/main/java/com/zero/wallet/messaging/WalletDebitRequestedConsumer.java:35, docs/adr/ADR-010-Message-Delivery-
  Guarantees.md:12); create Flyway schema and idempotency indexes for wallet/transaction/outbox tables (docs/services/WALLET-SERVICE.md:24, docs/adr/ADR-004b-database-per-service-pattern.md:73). Prompt: “Refactor wallet REST to read-only, add
  transaction history, and wire DLQ/backoff per docs/services/WALLET-SERVICE.md.”
- [ ] wagering-service (~55%): compute combinations and stake math inside gRPC mapper instead of hard-coded defaults (docs/design/domain/rules/bet-rules.md:160, wagering-service/wagering-application/src/main/java/com/zero/wagering/
  application/grpc/WageringGrpcService.java:124); persist saga states through wallet refund/ticket emissions to fulfil reject flow (docs/design/events/sagas/placeBet-saga.md:1, wagering-service/wagering-domain/wagering-application-service/
  src/main/java/com/zero/wagering/domain/application/service/PlaceBetApplicationService.java:205); extend integration tests across wallet/pool for debit-failed and refund paths (docs/design/domain/usecases/UC-005-SettlePayouts-RejectFlow.md:1); align gRPC
  metadata/auth with ADR-007 conventions (docs/adr/ADR-007-gRPC-Service-Contracts.md:12). Prompt: “Implement combination expansion and saga refund completion, then add integration tests for wallet failure paths.”
- [ ] pool-service (~50%): publish BetRegistered/PoolTotalsUpdated via outbox before deleting pending bets (docs/design/events/flows/pool-event-flow.md:8, pool-service/pool-domain/pool-application-service/src/main/java/com/zero/pool/domain/
  application/service/PoolRegistrationCoordinator.java:33); add DLQ-aware Kafka consumers for wallet debits per resilience policy (docs/adr/ADR-014-resilience-and-error-handling-strategy.md:34, pool-service/pool-messaging/src/main/java/com/
  zero/pool/messaging/WalletDebitedConsumer.java:28); expose reconciliation API + projection persistence with expiry (docs/design/events/flows/pool-event-flow.md:22, pool-service/pool-application/src/main/java/com/zero/pool/application/web/
  PoolQueryController.java:24); add Flyway schema for pool ledger/outbox tables (docs/adr/ADR-004b-database-per-service-pattern.md:73). Prompt: “Wire pool outbox publishing and reconciliation endpoints while adding resilient consumers per
  ADR-014.”
- [ ] settlement-service (~30%): implement BetRegistered/RaceResult consumers and batch job to settle payouts (docs/design/services/SETTLEMENT-DESIGN.md:9, settlement-service/settlement-application/src/main/java/com/zero/settlement/
  application/query/SettlementQueryService.java:14); publish BetSettled and wallet credit commands via outbox (docs/design/services/SETTLEMENT-DESIGN.md:13, docs/adr/ADR-001-Events-And-Outbox.md:16); build reconciliation + reject-flow
  orchestration endpoints (docs/design/domain/usecases/UC-005-SettlePayouts-RejectFlow.md:1); add Flyway migrations for projection/ledger schemas (docs/design/services/SETTLEMENT-DESIGN.md:24). Prompt: “Add settlement ingestion and batch payouts, then
  expose reconciliation endpoints per SETTLEMENT-DESIGN.md.”
- [ ] event-service (~60%): align topic names/payloads with lifecycle contract and register schemas (docs/design/events/flows/event-flow.md:8, event-service/event-messaging/src/main/java/com/zero/event/messaging/publisher/
  KafkaRaceEventPublisher.java:66); persist pool activation/cancellation metadata with proper migrations (docs/design/events/flows/event-flow.md:15, event-service/event-dataaccess/src/main/java/com/zero/event/dataaccess/race/adapter/
  RaceRepositoryAdapter.java:17); expose meeting/race search projections for downstream services (docs/design/events/flows/event-flow.md:5); add Kafka contract tests per ADR-010 (docs/adr/ADR-010-Message-Delivery-Guarantees.md:12). Prompt:
  “Finish race lifecycle topics and migrations, then add Kafka contract tests per event-flow.md.”
- [ ] event-info-service (~40%): add GraphQL schema + SSE controllers matching design outputs (docs/services/EVENT-INFO-SERVICE.md:13, event-info-service/event-info-application/src/main/java/com/zero/eventinfo/application/api/
  RaceInfoController.java:22); persist projections with versioning/freshness metadata (docs/design/events/flows/event-info-event-flow.md:24, event-info-service/event-info-domain/event-info-application-service/src/main/java/com/zero/eventinfo/
  application/service/RaceProjectionService.java:28); introduce Kafka Streams or embedded Kafka tests for lag/backfill (docs/services/EVENT-INFO-SERVICE.md:23); enforce auth scopes and caching policy per ADR-013 (docs/adr/ADR-013-security-
  and-access-control-model.md:28). Prompt: “Build Event Info GraphQL/SSE projections and enforce freshness per EVENT-INFO-SERVICE.md.”
- [ ] notification-service (~30%): switch consumer to TicketUpdated/WalletRefundCompleted events and map templates/channel routing (docs/services/NOTIFICATION-SERVICE.md:12, notification-service/notification-messaging/src/main/java/com/
  zero/notification/messaging/KafkaNotificationListener.java:37); implement retry/backoff + DLQ per channel matrix (docs/services/NOTIFICATION-SERVICE.md:37, docs/adr/ADR-014-resilience-and-error-handling-strategy.md:34); add outbox + Kafka
  publisher for NotificationDispatched/Failed (docs/services/NOTIFICATION-SERVICE.md:17, docs/adr/ADR-001-Events-And-Outbox.md:16); secure provider credentials via Vault (docs/adr/ADR-013-security-and-access-control-model.md:42). Prompt:
  “Update notification listener to new ticket/refund events and add template-driven retries per NOTIFICATION-SERVICE.md.”
- [ ] orchestrator-service (~40%): consume Kafka LegSettled events instead of REST to continue roll bets (docs/adr/ADR-004-RollBet-Orchestration.md:10, orchestrator-service/orchestrator-application/src/main/java/com/zero/orchestrator/
  application/api/WorkflowController.java:34); persist workflow retries with saga framework (docs/adr/ADR-014-resilience-and-error-handling-strategy.md:42, orchestrator-service/orchestrator-domain/orchestrator-application-service/src/main/
  java/com/zero/orchestrator/application/service/WorkflowService.java:20); publish RollBetContinued/MultiLegBetCompleted with idempotency (docs/adr/ADR-004-RollBet-Orchestration.md:14, docs/adr/ADR-010-Message-Delivery-Guarantees.md:12); add
  multi-leg integration tests covering compensations (docs/design/events/flows/orchestrator-event-flow.md:8). Prompt: “Wire Kafka-driven roll-bet orchestration with saga persistence and publish continuation events per ADR-004.”
- [ ] shared modules (~45%): extend combinatorics utilities for bet expansion (docs/design/domain/rules/bet-rules.md:160, common/common-domain/src/main/java/com/zero/common/domain/strategies/OrderedEqualsTopNStrategy.java:1); refresh protobuf
  definitions/stubs for wallet, ticket, settlement topics (docs/adr/ADR-007-gRPC-Service-Contracts.md:14, common-proto/src/main/proto/services/wagering.proto:1); implement logging/OTel/security starters to replace empty stubs (docs/adr/ADR-
  012-observability-logging-and-distributed-tracing.md:19, infrastructure/logging-monitoring/src/main/java/com/zero/infrastructure/logging/monitoring/package-info.java:1); add GitHub Actions & Helm scaffolding per deployment ADR (docs/adr/
  ADR-015-configuration-and-deployment-strategy.md:13). Prompt: “Expand shared starters (OTel/security) and regenerate proto/contracts to unblock downstream services.”

### 2. Required Technologies & Learning Checklist

- Spring Boot 3.x stack (Web, Data, Kafka, Validation, Security) for service scaffolding (docs/TASKS.md:24, docs/adr/ADR-014-resilience-and-error-handling-strategy.md:13).
- Apache Kafka, schema registry, and the transactional outbox pattern (docs/adr/ADR-001-Events-And-Outbox.md:16, docs/adr/ADR-010-Message-Delivery-Guarantees.md:28).
- Protocol Buffers & gRPC contract-first development (docs/adr/ADR-007-gRPC-Service-Contracts.md:12, common-proto/src/main/proto/services/wagering.proto:1).
- PostgreSQL with Flyway/Liquibase per service database ownership (docs/adr/ADR-004b-database-per-service-pattern.md:49, docs/adr/ADR-015-configuration-and-deployment-strategy.md:57).
- Docker, Helm, Kubernetes, and GitOps workflows for delivery (docs/adr/ADR-015-configuration-and-deployment-strategy.md:13).
- OpenTelemetry tracing/metrics/logging integration (docs/adr/ADR-012-observability-logging-and-distributed-tracing.md:19).
- Vault or cloud KMS for secrets management (docs/adr/ADR-013-security-and-access-control-model.md:42).
- Test stack covering unit, contract, integration, performance, and chaos testing (docs/adr/ADR-016-testing-and-certification-framework.md:17).

### 3. Scaffolding or Bootstrapping Still Needed

- Harden the shared Kafka auto-config starter with topic factories, error handlers, and schema registry wiring (docs/adr/ADR-010-Message-Delivery-Guarantees.md:28, infrastructure/kafka/kafka-config-data/src/main/java/com/zero/infrastructure/
  kafka/config/KafkaConfigData.java:1).
- Deliver an outbox relay and replay tooling shared module (docs/adr/ADR-001-Events-And-Outbox.md:16, common/common-dataaccess/src/main/java/com/zero/common/dataaccess/outbox/OutboxMessageCleanupScheduler.java:1).
- Build observability starter (OTel exporters, structured logging filters) where logging-monitoring module is currently a stub (docs/adr/ADR-012-observability-logging-and-distributed-tracing.md:19, infrastructure/logging-monitoring/src/main/
  java/com/zero/infrastructure/logging/monitoring/package-info.java:1).
- Provide security starter for JWT/mTLS enforcement and Kafka ACL helpers (docs/adr/ADR-013-security-and-access-control-model.md:13).
- Implement resilience starter (Resilience4j policies, DLQ helpers) and saga framework adapters (docs/adr/ADR-014-resilience-and-error-handling-strategy.md:13, infrastructure/saga-framework/src/main/java/com/zero/infrastructure/saga/
  framework/package-info.java:1).
- Standardize CI/CD workflows and Helm chart templates per ADR-015 (docs/adr/ADR-015-configuration-and-deployment-strategy.md:35).

### 4. Recommended Implementation Sequence

1. Stabilize shared foundations: finish Kafka/outbox starters and regenerate protobuf/grpc artifacts (docs/adr/ADR-001-Events-And-Outbox.md:16, common-proto/src/main/proto/services/wagering.proto:1).
2. Finalize topic catalog + schema registry subjects before service work (docs/adr/ADR-010-Message-Delivery-Guarantees.md:28).
3. Complete wallet service (commands, events, schema) so sagas have a reliable money backbone (docs/services/WALLET-SERVICE.md:9).
4. Extend wagering saga logic/tests once wallet guarantees exist (docs/design/events/sagas/placeBet-saga.md:1).
5. Implement pool outbox + rejection flows to unblock settlement (docs/design/events/flows/pool-event-flow.md:8).
6. Build settlement ingestion/batch pipeline and wallet credit publishing (docs/design/services/SETTLEMENT-DESIGN.md:9).
7. Upgrade event-info projections with GraphQL/SSE once upstream events are stable (docs/services/EVENT-INFO-SERVICE.md:13).
8. Align notification + orchestrator services on new events/confidence loop (docs/services/NOTIFICATION-SERVICE.md:12, docs/adr/ADR-004-RollBet-Orchestration.md:10).
9. Roll out observability, security, and resilience starters platform-wide (docs/adr/ADR-012-observability-logging-and-distributed-tracing.md:19, docs/adr/ADR-013-security-and-access-control-model.md:13, docs/adr/ADR-014-resilience-and-error-
   handling-strategy.md:13).
10. Finish deployment automation, CI gating, and end-to-end certification suites (docs/adr/ADR-015-configuration-and-deployment-strategy.md:35, docs/adr/ADR-016-testing-and-certification-framework.md:17).

- Suggested next step: once shared starters are refreshed, run targeted module builds (mvn -pl wallet-service -am verify) to validate incremental progress before attempting a full reactor build with network access.
