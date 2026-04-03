# Zero Project – Implementation Phase Prompt for Codex

## Objective

Guide Codex to examine the Zero Project’s design and codebase, derive a structured **Statement of Work (SOW)**, and identify the hands-on implementation roadmap. This prompt should be used inside `.codex/prompts/IMPLEMENTATION.md` for automated or assisted development.

---

## Prompt for Codex

You are the **Codex implementation agent** for the **Zero Project horse racing betting system**. The repository contains detailed design documents under `docs/` (including ADR-000 to ADR-017, YAML schemas, use cases, and architecture diagrams) and source code modules under `zero-system/`.

### Tasks

1. **Examine and Cross‑Examine the Design and Codebase**

    * Read and interpret the architecture, ADRs, and design files in the `docs/` folder.
    * Review the `src/` and `pom.xml` of each module to assess implemented vs. missing logic.
    * Identify mismatches or incomplete sections between documentation and code (e.g., missing controllers, services, event consumers, configuration files, or protobuf definitions).

2. **Produce a Statement of Work (SOW) / To‑Do List**

    * List all pending coding tasks grouped by microservice: `wallet-service`, `wagering-service`, `pool-service`, `settlement-service`, `event-service`, `event-info-service`, `notification-service`, and shared modules (`common-domain`, `common-proto`).
    * Include required domain entities, command/query handlers, Kafka event producers/consumers, REST/gRPC APIs, database migrations, and integration tests.
    * Highlight dependencies (e.g., implement `BetPlaced` event before Settlement listeners).
    * Reference relevant ADRs for each area (e.g., ADR‑004 Roll Bet Orchestration, ADR‑010 Message Delivery Guarantees).

3. **Identify Required Technologies and Learning Areas**
   Highlight the technologies and frameworks a developer must master to start coding hands‑on:

    * **Spring Boot 3.x** – WebFlux/MVC, Data JPA, Kafka, Security, Validation, Testing.
    * **Apache Kafka** – topics, producer/consumer configuration, Outbox pattern, DLQ handling.
    * **Protocol Buffers & gRPC** – service contracts, code generation, inter‑service communication.
    * **PostgreSQL + Flyway** – schema migrations, persistence, query optimization.
    * **Docker, Helm, Kubernetes** – deployment consistency and CI/CD (ADR‑015).
    * **OpenTelemetry** – tracing/logging integration (ADR‑012).
    * **Vault or KMS** – secret management (ADR‑013).
    * **Testing Frameworks** – JUnit 5, Testcontainers, Pact, Gatling, ChaosMesh.

4. **List Additional Scaffolding or Bootstrapping Required**

    * Common Kafka configuration (`KafkaConfig`, `KafkaTopics`, `KafkaErrorHandler`).
    * Shared base packages (`common-domain`, `common-events`, `common-test`).
    * Protobuf `.proto` files and build plugins in `common-proto`.
    * Observability starter (OTel auto‑config, log formatters).
    * Security starter (JWT validation, mTLS setup).
    * Resilience starter (Resilience4j policies).
    * GitHub Actions workflows for CI/CD with code quality gates.

5. **Recommend Coding Milestones / Implementation Sequence**
   Suggest a logical progression for hands‑on development:

    1. Verify `common-proto` builds (protobuf plugin setup).
    2. Finalize `KafkaTopics` constants and event schemas.
    3. Implement **Wallet Service** CRUD + Kafka event producer.
    4. Implement **Wagering Service** PlaceBet Saga + validation + Kafka integration.
    5. Implement **Pool Service** aggregation logic and dividend computation stubs.
    6. Implement **Settlement Service** event consumers and payout workflows.
    7. Implement **Event Info Service** projections + GraphQL/SSE endpoints.
    8. Integrate **Notification & Orchestrator Services** (for Roll Bets, ADR‑004).
    9. Add Observability (ADR‑012) and Security (ADR‑013) starters.
    10. Complete integration tests and deploy to staging using Helm (ADR‑015).

### Output Format Expected from Codex

```
### 1. SOW / To‑Do List by Module
- [ ] wallet‑service: ...
- [ ] wagering‑service: ...
- [ ] ...

### 2. Required Technologies & Learning Checklist
- Spring Boot, Kafka, gRPC, PostgreSQL, etc.

### 3. Scaffolding or Bootstrapping Still Needed
- ...
**File Location:** `.codex/prompts/IMPLEMENTATION.md`
### 4. Recommended Implementation Sequence
1. ...
```

### Goal

Deliver a detailed, developer‑ready **action plan** mapping design to code, identifying missing scaffolding, and outlining next steps for coding implementation.

---

**File Location:** `IMPLEMENTATION.md`
**Usage:** Run `codex run --prompt IMPLEMENTATION.md` or open inside IntelliJ Codex Agent for guided implementation generation.

---

## Repository Review Snapshot — 2025-12-09

### 1. SOW / To-Do List by Module
- [ ] **Shared foundation** (`common-domain`, `common-api`, `common-proto`, `infrastructure/outbox-framework`)
  * `common/common-domain/src/main/java/com/zero/common/domain/**` already declares Money/Stake/Selection value objects plus event DTOs. Remove duplicate wallet/pool aggregates that still live inside individual services and document canonical ownership in `docs/design/domain/DOMAIN-GLOSSARY.md`.
  * `common-proto/src/main/proto` is empty. Author protobuf contracts that mirror `docs/schemas/*` and `docs/design/events/system-event-map.md`, then wire them into `ProtobufEventMapper` so Kafka/gRPC payloads stay compliant with ADR-007.
  * Harden schema enforcement: `PayloadValidator` currently only checks for blank payloads. Plug JSON Schema or protobuf descriptor validation into the Kafka consumers and emit failure metrics as mandated by ADR-010.
  * Normalize Kafka envelope usage—`event-info-service/event-info-messaging-adapter/KafkaEventInfoListener.java`, `notification-service/notification-messaging-adapter/KafkaNotificationListener.java`, and `orchestrator-service/orchestrator-messaging-adapter/KafkaWorkflowListener.java` still deserialize ad-hoc JSON. Move them to `KafkaEventConsumer` + `EventEnvelope` from `common-domain` and register canonical topic constants from `KafkaTopics`.
  * Backfill CI/tooling (GitHub Actions, lint, dependency scanning) so every module inherits the ADR-015 deployment story.

- [ ] **wallet-service** (`wallet-service/*`, ADR-010, ADR-013)
  * REST is read-only (`wallet-api/.../WalletRestController.java`). Add POST/PATCH endpoints and a gRPC façade so debit/credit/refund flows exercise `WalletApplicationService` rather than Kafka-only entry points, and enforce auth scopes from ADR-013.
  * `wallet-api/src/main/resources/application.yml` currently sets only the application name. Provide datasource/Kafka properties plus Flyway migrations for the `wallet` and `wallet_transaction` tables managed by `wallet-persistence-adapter` instead of relying on inferred schemas.
  * Finish Kafka + DLQ plumbing: align consumer group IDs with ADR-010, document the DLQ publisher, and add Testcontainers flows for the debit/credit/refund consumers and bet lifecycle handlers under `wallet-messaging-adapter`.
  * Extend metrics/observability (Micrometer + OpenTelemetry) and add actuator/security hardening for the new command APIs.

- [ ] **wagering-service** (`wagering-service/*`, ADR-002, ADR-006)
  * Domain/application/gRPC layers exist (`PlaceBetApplicationService`, `WageringGrpcService`), but events emit directly via `KafkaEventPublisher`. Introduce the shared outbox so bet/ticket events and wallet debit requests honour ADR-010 delivery guarantees.
  * Replace manual topic properties in `wagering-api/src/main/resources/application.yml` with canonical `KafkaTopics` constants and annotate outbound events from `KafkaWageringEventGateway` with schema references.
  * Persist idempotency reservations and saga state with TTL enforcement (`wagering-domain/.../IdempotencyRecordRepository`) instead of in-memory fallbacks, and add integration tests that drive PlaceBet → Wallet Debit → Pool Registration via the Kafka consumers under `wagering-messaging-adapter`.
  * Align validation/security: surface REST/gRPC errors consistently with ADR-013, add rate limiting, and provide Pact/Testcontainers suites that guard `WageringRestController` and `WageringGrpcService`.

- [ ] **pool-service** (`pool-service/*`, ADR-009)
  * Finish event ingestion: `PoolRegistrationConsumer` handles `pool.register.requested.v1`, but `BetCancelledConsumer` still targets literal `bet.cancelled`. Move all consumers/producers to `KafkaTopics` and enforce schema refs per ADR-010.
  * Implement persistence + migrations for pool definitions, ledgers, pending bets, and odds projections handled by `pool-persistence-adapter`; today everything depends on JPA auto-DDL.
  * Flesh out projection writers (Redis + JDBC) and export odds snapshots so dividend service can rely on the same structure described in `docs/design/services/WAGERING-SERVICE.md` and `docs/design/events/flows/wagering-event-flow.md`.
  * Add API + messaging tests that cover `PoolAdminController`, `PoolReconciliationController`, and the outbox publisher in `pool-messaging-adapter`.

- [ ] **dividend-service** (`dividend-service/*`, ADR-003)
  * Wire `DividendCalculationService` to actual Kafka listeners so `PoolSnapshotData` and `RaceResultPublishedData` reach `dividend-persistence-adapter`, and ensure snapshots/results survive restarts instead of being memory-only.
  * Expand `ProtobufEventMapper` to support dividend payloads end-to-end and emit `DividendDeclaredData` via Kafka (current gateway only wraps `KafkaEventPublisher`).
  * Provide Flyway migrations + projections for snapshot, race-result, and declaration tables, along with integration tests that replay UC-004 from `docs/design/domain/usecases/UC-004-ComputeDividends.md`.

- [ ] **settlement-service** (`settlement-service/*`, ADR-003, ADR-010)
  * `SettlementProcessingService` produces wallet instructions via `OutboxPublishingWalletSettlementGateway`, but inbound consumers are not wired to canonical schemas/topics yet. Implement Kafka configuration, schema validation, and DLQ handling.
  * Build Flyway migrations for bet storage/settlement tables under `settlement-persistence-adapter` and publish health/read APIs per `docs/design/services/SETTLEMENT-DESIGN.md`.
  * Add integration tests that replay `DividendDeclaredData` → `BetSettledData` → wallet payout/refund, and hook settlement metrics/alerts into the Observability starter.

- [ ] **event-service** (`event-service/*`, ADR-000, ADR-009)
  * `RaceController` + `RaceLifecycleService` are implemented, but the service design doc is missing. Create `docs/design/services/EVENT-SERVICE.md` to mirror ADR-009 responsibilities (race scheduling, lifecycle, pool orchestration).
  * Align `KafkaRaceEventPublisher` with `KafkaTopics.EVENT_EVENTS`, add schema references, and back the publisher with an outbox to avoid losing lifecycle events.
  * Ensure JPA entities in `event-persistence-adapter` have Flyway migrations and add repository tests that guard meeting/race uniqueness and pool status transitions.
  * Surface projection/webhook endpoints for downstream services (Event Info, Notification) as described in `docs/design/events/flows/system-event-map.md`.

- [ ] **event-info-service** (`event-info-service/*`, UC-006)
  * REST queries exist (`RaceInfoController`), but GraphQL + SSE streams promised in `docs/design/domain/usecases/UC-006-QueryEventInfo.md` are missing. Add the GraphQL schema plus subscription endpoints and caching headers.
  * Convert `KafkaEventInfoListener` to use the canonical `EventEnvelope` + `KafkaEventConsumer` and drop manual JSON maps; include schema enforcement so projections stay in sync.
  * Finish persistence migrations for projection tables under `event-info-persistence-adapter` and add read consistency tests (meeting, phase, payout aggregation).

- [ ] **notification-service** (`notification-service/*`, ADR-011, ADR-013)
  * Domain + REST/dispatch exist, yet topic usage is ad-hoc (`workflow.completed`, `workflow.failed`). Align consumers/publishers with the canonical topic catalog and wrap them with `KafkaTopics` + schema validation.
  * Add template management and localization so `NotificationChannelAdapter` implementations are not hard-coded, and plug Vault/secret loading for external credentials per ADR-013.
  * Provide integration tests that drive the Kafka listener → dispatcher → repository path and verify DLQ/error handling.

- [ ] **workflow orchestrator** (`orchestrator-service/*`, ADR-004)
  * HTTP APIs and domain logic are present, but Kafka listeners/publishers still use bespoke envelopes (`orchestrator-messaging-adapter/EventEnvelope.java`) and hard-coded topics. Replace them with the shared envelope classes + `KafkaTopics.ORCHESTRATOR_EVENTS`, and add saga state transitions for roll-bet continuation per `docs/design/events/sagas/placeBet-saga.md`.
  * Back the workflow event publisher with the shared outbox/resilience stack to satisfy ADR-004 retry requirements.
  * Add reconciliation/monitoring endpoints and pact tests with Notification + Wagering so roll-bet orchestration remains observable.

### 2. Required Technologies & Learning Checklist
- **Spring Boot 3.x / Spring Cloud** — MVC + WebFlux controllers (`WalletRestController`, `PoolAdminController`), Spring for GraphQL (planned for Event Info), Spring Security (ADR-013), Actuator, Scheduling (`WalletOutboxPublisher`).
- **Spring Data JPA & Flyway** — Entities across wallet, wagering, pool, settlement, and event services rely on converters; migrations must codify these schemas instead of `ddl-auto`.
- **Spring Kafka & Schema Registry** — Consumers derive from `KafkaEventConsumer`, but several modules still parse JSON manually. Learn how to plug Kafka clients into Schema Registry + DLQ/Retry per ADR-010.
- **gRPC + Protocol Buffers** — `wagering-api` exposes `WageringGrpcService`; `common-proto` must be populated and generated classes consumed consistently.
- **Redis & Projections** — `pool-api/odds/PoolRedisConfiguration.java` shows Redis-backed odds caching; Event Info projections will reuse similar infrastructure.
- **PostgreSQL & Testcontainers** — Primary persistence target for wallet, wagering, pool, settlement, and event services; integration tests should leverage Testcontainers for repeatability.
- **Micrometer + OpenTelemetry** — Metrics hooks exist (e.g., `WalletMetricsConfiguration`); roll out ADR-012 tracing/logging and propagate `traceparent` headers via `EventHeaders`.
- **Vault/KMS & WebClient** — Notification adapters call external providers via `WebClient`; secure credentials, TLS, and secrets per ADR-013/ADR-015.
- **Async/Resilience Patterns** — Outbox pattern (`infrastructure/outbox-framework`), Resilience4j auto-config, retry/backoff strategies for saga/orchestrator flows.

### 3. Scaffolding or Bootstrapping Still Needed
1. **Schema + Proto parity** — Generate `.proto` files plus JSON schemas from `docs/schemas` and bundle them with the build so `PayloadValidator` and client stubs stay synchronized.
2. **Kafka + DLQ conventions** — Centralize consumer config, error handlers, and topic metadata inside `common-api/kafka`; replace literal topics (`bet.cancelled`, `workflow.*`) with `KafkaTopics`.
3. **Database migrations** — Author Flyway scripts per service (`wallet-service`, `wagering-service`, `pool-service`, `settlement-service`, `event-service`, `event-info-service`, `notification-service`) and ensure CI enforces them.
4. **Security & observability starters** — Finalize the shared security module (OAuth2 resource server, mTLS) plus OpenTelemetry exporters so all services inherit ADR-013/ADR-012 defaults.
5. **CI/CD + IaC** — Provision GitHub Actions workflows, docker-build stages, and Helm charts per service, referencing `docker/` + `docs/deployment/`.
6. **Documentation gap closure** — Create missing service design docs (Wallet, Pool, Event, Event Info, Notification, Orchestrator) under `docs/design/services/` and update diagrams in `docs/design/diagrams/architecture/` to reflect current modules.

### 4. Recommended Implementation Sequence
1. **Stabilize shared foundations** — Finish `common-proto`, schema validation, and Kafka topic normalization; update docs + CI so every module compiles against the same contracts.
2. **Wallet + Wagering hardening** — Ship wallet command APIs/migrations and wagering outbox/idempotency flows; these are prerequisites for pool + settlement per ADR-002/ADR-010.
3. **Pool + Dividend + Settlement flow** — Complete pool event ingestion and odds projections, wire dividend calculations to race results, then finalize settlement wallet instructions (ADR-003/ADR-009).
4. **Event + Event Info ecosystem** — Publish authoritative race lifecycle events with outbox semantics, implement Event Info projections/GraphQL so read models stay current (UC-006).
5. **Orchestrator + Notification** — Adopt shared envelope/topic conventions, finish roll-bet continuation, and ensure Notification service consumes/publishes per ADR-004/ADR-011.
6. **Cross-cutting concerns** — Layer in observability, security, CI/CD, and compliance artefacts (ADR-012, ADR-013, ADR-015, ADR-017) once the functional flows are covered.
