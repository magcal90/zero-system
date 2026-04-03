# Zero Project – Developer Implementation Checklist

_Updated 2025-12-09 after full repository review._

This checklist tracks hands-on implementation work needed to bring the Zero Project codebase in line with the ADRs and design artefacts under `docs/`. Use it as the day-to-day guide for pairing, PR prep, and Codex prompt inputs.

---

## 🧩 1. Repository & Environment Setup

* [x] Clone `zero-system` and verify Maven builds across all child modules (`mvn -pl common-domain,wallet-service clean verify`).
* [x] Install JDK 21 + Maven 3.9+ and enable the shared `.mvn/wrapper` for CI reproducibility.
* [ ] Provide a `.env.local` (or Vault dev secrets) containing Kafka, Postgres, Vault, and Graphite endpoints for local runs.
* [ ] Run `mvn -pl common-proto generate-sources` once `.proto` files land to ensure the protobuf toolchain works on all platforms.
* [ ] Start Kafka, Schema Registry, and PostgreSQL via `docker-compose.yml` (currently spins up Kafka + PG only—extend it for schema registry + Redis used by pool/event-info services).
* [ ] Validate `application.yml` per service exposes `dev`, `test`, and `stage` profiles; only wagering currently sets datasource/Kafka defaults.

---

## 🧱 2. Shared Foundation Modules

### `common-domain`
* [x] Money/Stake/Percent and bet selection utilities implemented under `common/common-domain/src/main/java/com/zero/common/domain/**`.
* [ ] Deduplicate wallet/pool aggregate definitions (also reimplemented inside `wallet-domain` and `pool-domain`) and document canonical ownership in `docs/design/domain/DOMAIN-GLOSSARY.md`.
* [ ] Publish fresh diagrams under `docs/design/diagrams/domain/` that reference the actual Java packages.

### `common-api`
* [x] `KafkaTopics`, `KafkaEventPublisher`, envelope/schema validators, and observability/resilience auto-configs exist.
* [ ] Extend `PayloadValidator`/`SchemaRegistryResolver` to load JSON schema + protobuf descriptors so consumers fail fast when payloads drift from `docs/schemas`.
* [ ] Provide a starter `KafkaClientProperties` bean (bootstrap servers, DLQ topics, error handlers) that every service can import instead of hard-coded YAML.
* [ ] Export OpenTelemetry starter defaults (service.name, propagators) and wire `EventHeaders` tracing metadata into all publishers/consumers.

### `common-persistence-adapter` + `infrastructure/outbox-framework`
* [x] Outbox entities/repositories and the Spring Boot starter exist (see `infrastructure/outbox-framework/src/main/java/com/zero/infrastructure/outbox/**`).
* [ ] Add DDL/Flyway scripts for the shared outbox table and expose migration snippets for each service schema.
* [ ] Publish examples/tests showing how to embed `OutboxMessageWriter` into new services beyond wallet/pool/settlement.

### `common-proto`
* [ ] Create `.proto` files for events + services listed in `docs/schemas` and ADR-007 (wallet, wagering, pool, settlement, event, event-info, notification, orchestrator).
* [ ] Generate Java stubs and wire `ProtobufEventMapper` to every payload currently handled via manual Jackson mapping.
* [ ] Publish proto versioning guidance (branching, backward compatibility) inside `common-proto/README.md`.

---

## 💳 3. Core Services

### Wallet Service (`wallet-service/*`)
* [x] Domain + application layers (`WalletApplicationService`, `OutboxPublishingWalletEventGateway`) and Kafka consumers exist.
* [ ] Add POST/PATCH REST endpoints for operator/admin actions; introduce gRPC only if a proven synchronous decision boundary requires it.
* [ ] Supply datasource/Kafka config plus Flyway migrations for the wallet + transaction tables (currently only `spring.application.name` is configured).
* [ ] Expand integration tests (Web + Kafka + DB) to cover debit/credit/refund flows and DLQ behaviour for `WalletDebitRequestedConsumer`, `WalletCreditRequestedConsumer`, `WalletRefundRequestedConsumer`, and bet lifecycle listeners.
* [ ] Apply ADR-013 security (OAuth scopes, header validation) and document rate limits per channel.

### Wagering Service (`wagering-service/*`)
* [x] REST + bounded synchronous entry points (`WageringRestController`, `WageringGrpcService`) and rich domain logic (`PlaceBetApplicationService`).
* [ ] Introduce an outbox for bet/ticket events so `KafkaWageringEventGateway` no longer publishes directly, and persist idempotency records via the JPA adapters.
* [ ] Replace literal Kafka topic names in `application.yml` with `KafkaTopics` and add schema references for produced events (BetPlaced, WalletDebitRequested, PoolRegistrationRequested).
* [ ] Add Testcontainers suites covering PlaceBet → Wallet Debit → Pool Registration, validating saga state persistence and wallet failure handling.
* [ ] Implement ADR-013 controls (per-channel throttling, JWT scopes) and publish API documentation (SpringDoc/OpenAPI).

### Pool Service (`pool-service/*`)
* [x] Domain + application services for pool management, reconciliation, and odds projections exist.
* [ ] Align all messaging components (`PoolRegistrationConsumer`, `BetCancelledConsumer`, `PoolOutboxPublisher`) with `KafkaTopics` and schema validation; remove literals like `bet.cancelled`.
* [ ] Provide Flyway migrations for pool_def, pool_ledger, pending_bet, and projection tables used by `pool-persistence-adapter`.
* [ ] Harden Redis + JDBC projection writers with TTL/purge jobs and add reconciliation APIs/tests for `PoolReconciliationController`.
* [ ] Document pool-service design (missing under `docs/design/services/`).

### Dividend Service (`dividend-service/*`)
* [x] Domain calculator + repository interfaces implemented.
* [ ] Add Kafka listeners for `PoolSnapshotData` and `RaceResultPublishedData`, persisting snapshots/results through `dividend-persistence-adapter`.
* [ ] Emit `DividendDeclaredData` via Kafka using canonical envelopes and schema refs; extend `ProtobufEventMapper` accordingly.
* [ ] Supply Flyway migrations/tests for snapshot + declaration tables and document failure/backfill strategies.

### Settlement Service (`settlement-service/*`)
* [x] Settlement orchestration (`SettlementProcessingService`) and wallet instruction gateway exist.
* [ ] Wire inbound Kafka consumers (BetPlaced, BetRegistered, DividendDeclared) to canonical topics with schema validation + DLQ.
* [ ] Add schema migrations for bet + settlement tables and expose REST/GraphQL endpoints for settlement audits per `SETTLEMENT-DESIGN.md`.
* [ ] Build end-to-end tests from dividend declaration through wallet payouts/refunds (Testcontainers + Kafka).

### Event Service (`event-service/*`)
* [x] `RaceController`, DTOs, domain/application services, and JPA adapters exist.
* [ ] Create the missing service design doc under `docs/design/services/EVENT-SERVICE.md` linking ADR-009 responsibilities.
* [ ] Back `KafkaRaceEventPublisher` with the shared outbox and `KafkaTopics.EVENT_EVENTS`; attach schema refs + metadata.
* [ ] Add Flyway migrations/tests for `RaceEntity`/`RacePoolEntity` and provide domain events coverage (open, close, cancel, result).

### Event Info Service (`event-info-service/*`)
* [x] Read-model controllers + repositories implemented.
* [ ] Implement GraphQL + SSE endpoints promised in `UC-006-QueryEventInfo.md`, reusing the projection services.
* [ ] Refactor `KafkaEventInfoListener` to use `KafkaEventConsumer` + canonical `EventEnvelope` instead of manual JSON maps.
* [ ] Add Flyway migrations/tests for projection tables and document caching/invalidation rules.

### Notification Service (`notification-service/*`)
* [x] REST API, domain service, and dispatch adapters (email/SMS/webhook) exist.
* [ ] Align Kafka listeners/publishers with canonical topics and schema refs; remove literal `workflow.*` topic strings.
* [ ] Externalize channel templates + secrets via Vault/Config Server and add retry/backoff around `WebClient` calls.
* [ ] Add integration tests that cover Kafka listener → dispatch → repository updates and DLQ/outbox when dispatch fails.

### Workflow Orchestrator (`orchestrator-service/*`)
* [x] Workflow REST API + domain service implemented.
* [ ] Replace bespoke envelopes/topics with the shared `EventEnvelope` and `KafkaTopics.ORCHESTRATOR_EVENTS`; adopt the outbox for publisher reliability per ADR-004.
* [ ] Implement saga transitions for roll bet continuation + failure (link to `docs/design/events/sagas/placeBet-saga.md`).
* [ ] Provide monitoring/reconciliation endpoints plus contract tests with notification + wagering services.

### Other Modules
* [ ] `online-sale-service/` and `sale-terminal-service/` are still scaffolds—add service design docs and lightweight adapters once upstream flows stabilize.
* [ ] Ensure infrastructure helpers (`infrastructure/data-sync`, `infrastructure/logging-monitoring`) reflect the current observability + data movement requirements.

---

## ⚙️ 4. Infrastructure & Scaffolding

* [ ] Add Schema Registry deployment + health checks to `docker/` and helm charts; wire services to it.
* [ ] Provide reusable `KafkaTemplate`/`KafkaListener` factories with error handlers and idempotent producer settings.
* [ ] Build shared configuration processors for Redis (pool/event-info) and any remaining approved gRPC decision-boundary clients so bootstrap code is centralized.
* [ ] Update `docs/design/shared/prompts/` with refreshed Codex prompts for implementation, schema authoring, and CI fixes.

---

## 🔒 5. Security & Access (ADR-013)

* [ ] Implement OAuth2 Resource Server across services, providing role-to-scope mappings for wallet, wagering, pool, settlement, event, and notification APIs.
* [ ] Enforce mTLS for approved gRPC decision-boundary calls and inter-service REST calls; document certificate rotation.
* [ ] Add rate limiting + throttling per channel/service, especially on wallet + wagering write endpoints.
* [ ] Ensure secrets (SMTP, SMS, webhook tokens) are pulled from Vault or sealed `.env` files and never committed in configs.

---

## 🔍 6. Observability & Testing

* [ ] Roll out OpenTelemetry tracing + Micrometer metrics to every service; propagate `traceparent` headers via `EventHeaders` when publishing Kafka events.
* [ ] Centralize structured JSON logging (service + correlation IDs) and ship logback configs per ADR-012.
* [ ] Expand automated tests:
  * Wallet/Wagering/Pool/Settlement: Testcontainers + Kafka integration suites.
  * Notification/Orchestrator: Pact or contract tests for workflow events.
  * Event/Event-Info: GraphQL + projection tests, load/perf tests for odds projections.
* [ ] Add chaos/resilience tests (Kafka outages, DB failovers) leveraging ADR-014 guidelines.

---

## 🚀 7. Deployment & CI/CD (ADR-015)

* [ ] Create GitHub Actions pipelines (build, unit, integration, security scan, image publish) for every module.
* [ ] Author Helm charts/ArgoCD apps per service, including Kafka topic + database provisioning hooks.
* [ ] Define staging smoke tests (API + Kafka health) and document rollback procedures.
* [ ] Ensure container images include OTEL + security defaults and publish SBOMs for compliance.

---

## 🧾 8. Compliance & Audit (ADR-017)

* [ ] Implement audit logging (bet placement, wallet operations, settlement events) with consistent schema + retention.
* [ ] Hook audit events into a centralized aggregation service or data lake; document replay tooling.
* [ ] Provide monthly mock audit reports/scripts for dev/test environments.

---

## 📅 9. Daily Progress Tracking Template

| Date       | Module             | Task                                | Status | Notes |
| ---------- | ------------------ | ----------------------------------- | ------ | ----- |
| yyyy-mm-dd | wallet-service     | Add POST /wallets/{id}/debit        | ☐ / ✅  |       |
| yyyy-mm-dd | wagering-service   | Wire outbox into Kafka gateway      | ☐ / ✅  |       |
| yyyy-mm-dd | pool-service       | Kafka schema validation for consumers | ☐ / ✅  |       |
| yyyy-mm-dd | settlement-service | Dividend → payout integration test  | ☐ / ✅  |       |
