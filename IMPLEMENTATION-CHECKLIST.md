# Zero Project – Developer Implementation Checklist

This checklist provides a practical breakdown of daily development and verification tasks for implementing the **Zero Project** codebase according to the architecture defined in the ADRs and design docs.

---

## 🧩 1. Repository & Environment Setup

* [ ] Clone `zero-system` repository and verify module structure.
* [ ] Set up JDK 21 and Maven 3.9+.
* [ ] Verify `common-proto` protobuf plugin compiles successfully.
* [ ] Start local Kafka, PostgreSQL, and Schema Registry (Docker Compose).
* [ ] Configure environment variables for Vault or local `.env` secrets.
* [ ] Validate `application.yml` profiles for `dev`, `test`, and `stage`.

---

## 🧱 2. Shared Foundation Modules

### `common-domain`

* [ ] Define base domain entities (Bet, Pool, Race, Ticket, Wallet, Transaction).
* [ ] Implement domain value objects and enums.

### `common-proto`

* [ ] Ensure `.proto` files for all events and gRPC services are defined.
* [ ] Add `maven-protobuf-plugin` configuration and validate codegen.
* [ ] Generate and publish protobuf artifacts to Maven local.

### `common-events`

* [ ] Implement base Kafka event wrapper (headers: `traceparent`, `correlationId`, `eventType`).
* [ ] Add serializers/deserializers and topic constants.

### `common-test`

* [ ] Create shared test utilities (KafkaTestUtils, TestClock, BaseIntegrationTest).

---

## 💳 3. Core Services

### Wallet Service

* [ ] Implement REST and gRPC APIs for wallet CRUD and transaction history.
* [ ] Implement Kafka producer for `WalletDebitRequested`, `WalletCreditCompleted`.
* [ ] Add event consumer for refund handling.
* [ ] Integrate Flyway migrations and JPA repositories.

### Wagering Service

* [ ] Implement PlaceBet API and Saga orchestration (Wallet + Pool integration).
* [ ] Add validation and bet combination logic (Bitmask rules, ADR-006).
* [ ] Integrate Kafka event production for `BetPlaced`, `BetRejected`, `TicketIssued`.
* [ ] Add idempotency token handling (ADR-002).

### Pool Service

* [ ] Implement bet aggregation and pool total updates.
* [ ] Handle `BetPlaced` and `BetCancelled` events.
* [ ] Compute estimated dividends and publish `PoolUpdated` events.

### Settlement Service

* [ ] Consume `RaceResultPublished` and compute dividends (ADR-003).
* [ ] Apply rounding and rule version tags.
* [ ] Publish `DividendDeclared` and `WalletCreditRequested`.

### Event Service

* [ ] Manage race, pool, and horse lifecycle (ADR-000, ADR-009).
* [ ] Publish events like `RaceOpened`, `RaceClosed`, `RaceResultPublished`.

### Event Info Service

* [ ] Build projection tables for race, pool, and dividend data.
* [ ] Implement GraphQL and SSE endpoints for UI.
* [ ] Integrate caching and last-updated timestamping.

### Notification Service

* [ ] Implement email/SMS/webhook templates for ticket updates and payouts.
* [ ] Subscribe to `TicketIssued`, `RefundProcessed`, `PayoutCompleted`.

### Workflow Orchestrator

* [ ] Implement roll bet orchestration logic (ADR-004).
* [ ] Listen for `LegSettled` → trigger next leg bet.
* [ ] Integrate retry/backoff and DLQ logic (ADR-014).

---

## ⚙️ 4. Infrastructure & Scaffolding

* [ ] Implement `KafkaConfig`, `KafkaProducerConfig`, `KafkaConsumerConfig`.
* [ ] Implement `Resilience4j` configuration for retries, circuit breakers.
* [ ] Integrate `OpenTelemetry` auto-instrumentation (ADR-012).
* [ ] Add global exception handlers with Problem+JSON.
* [ ] Integrate SpringDoc/OpenAPI 3 for REST endpoints.
* [ ] Add Dockerfiles for all microservices.

---

## 🔒 5. Security & Access

* [ ] Configure OAuth2 Resource Server (ADR-013).
* [ ] Implement JWT validation filter and scope-based method security.
* [ ] Enable mTLS for gRPC and service-to-service calls.
* [ ] Validate CORS, rate limits, and CSRF for UIs.

---

## 🔍 6. Observability & Testing

* [ ] Add structured JSON logging with correlation and trace IDs.
* [ ] Integrate Prometheus metrics and Grafana dashboards.
* [ ] Add integration and saga tests with Testcontainers.
* [ ] Implement performance tests (K6/Gatling) for Wagering flow.
* [ ] Add chaos/resilience tests simulating Kafka/DB outages.

---

## 🚀 7. Deployment & CI/CD

* [ ] Configure Helm charts per service (ADR-015).
* [ ] Create ArgoCD application manifests with environment overlays.
* [ ] Add GitHub Actions for CI (build, test, scan, sign, push).
* [ ] Validate blue/green and canary rollout configuration.
* [ ] Test rollback and disaster recovery procedures.

---

## 🧾 8. Compliance & Audit (ADR-017)

* [ ] Ensure audit log schema implemented in each service.
* [ ] Integrate Audit Service for centralized aggregation.
* [ ] Verify retention, PII masking, and replay tooling.
* [ ] Generate monthly audit reports (mock for dev env).

---

## 📅 9. Daily Progress Tracking Template

| Date       | Module             | Task                         | Status | Notes |
| ---------- | ------------------ | ---------------------------- | ------ | ----- |
| yyyy-mm-dd | wagering-service   | Implement BetController      | ☐ / ✅  |       |
| yyyy-mm-dd | settlement-service | Add dividend calculator test | ☐ / ✅  |       |

---

**Purpose:**  This checklist serves as a detailed roadmap and tracking guide for implementing the Zero Project microservices and completing the design-to-code transition phase.
