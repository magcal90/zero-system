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
