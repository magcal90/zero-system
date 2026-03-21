# Zero System MVP Presentation Brief (NotebookLLM Ready)

## Document Purpose
This document is a single-source briefing for generating an MVP presentation in NotebookLLM.

Focus areas:
- project background
- MVP objective
- MVP features
- system architecture

---

## 1) Project Background

Zero System is a microservices-based horse-racing betting platform built to prove an end-to-end wagering lifecycle with production-style architecture patterns.

The project was shaped around practical constraints:
- strong transaction integrity for money movement
- reliable event propagation across services
- modular bounded contexts for domain ownership
- reproducible local runtime for demo and verification

The implementation emphasizes architecture clarity over UI breadth. The MVP is intentionally headless-first, API/event-driven, and evidence-oriented.

---

## 2) MVP Objective

The MVP objective is to demonstrate a complete horse-racing bet lifecycle across core domains:

1. race lifecycle management (create/open/close/result)
2. pool activation and betting intake
3. wallet debit for stake collection
4. pool registration and totals updates
5. dividend calculation from pool + official result
6. settlement computation
7. wallet payout/refund outcomes

The MVP is considered successful when this lifecycle is repeatable and observable with:
- deterministic APIs/events
- database state evidence
- Kafka/connector pipeline evidence
- bounded failure handling (rejection/compensation paths)

---

## 3) MVP Feature Set

### 3.1 Core Business Features
- Horse-race pool betting flow from request to ticket outcome
- Representative product showcase:
  - `WIN`, `PLA`, `FCT`, `PFT`, `TCE`, `TRO`, `QTT`
- Race close + result ingestion
- Dividend declaration with canonical rounding policy
- Settlement and wallet credit/refund commands

### 3.2 Operational Features
- Debezium outbox connector set for active emitting services
- Kafka canonical topic strategy (`zero.<service>.<type>.v1`)
- DLQ-aware command handling for wallet command paths
- Runbook scripts for happy path, negative path, and runtime verification

### 3.3 Demo/Presentation Features
- End-to-end demo runbooks and request sets
- Event pipeline inspection scripts
- DB inspection scripts (including outbox visibility)
- Live presentation monitor:
  - `./scripts/mvp_presentation_view.sh --int001`

---

## 4) System Architecture

### 4.1 Architectural Style
- Microservices with database-per-service
- Event-driven inter-service propagation (Kafka)
- Transactional outbox + Debezium CDC for reliable publication
- Clean Architecture layering inside services
- DDD-aligned bounded contexts
- Saga-style orchestration for multi-step wagering workflows

### 4.2 Core Runtime Services (MVP stack)
- `event-service`
- `wagering-service`
- `pool-service`
- `dividend-service`
- `settlement-service`
- `wallet-service`
- infrastructure: `postgres`, `kafka`, `connect` (Debezium), `kafka-ui`

### 4.3 Bounded Context Responsibilities
- **Event Context**: race lifecycle and official result publication
- **Wagering Context**: ticket request intake, saga state, ticket outcome updates
- **Pool Context**: bet registration, pool totals, snapshot publication
- **Dividend Context**: dividend declaration from pool snapshots + results
- **Settlement Context**: payout/refund computation and settlement records
- **Wallet Context**: debit/credit/refund ledger operations and wallet events

### 4.4 Interaction Pattern (High-Level)

```mermaid
flowchart LR
  E[Event Service] -->|race events| K[(Kafka)]
  Wg[Wagering Service] -->|wallet cmd + pool cmd + betting events| K
  Wl[Wallet Service] <-->|wallet cmd/events| K
  P[Pool Service] <-->|pool cmd/events| K
  D[Dividend Service] <-->|pool+race input / dividend events| K
  S[Settlement Service] <-->|dividend input / settlement events + wallet cmd| K

  Wg --> Pg[(Wagering DB)]
  Wl --> Pw[(Wallet DB)]
  P --> Pp[(Pool DB)]
  D --> Pd[(Dividend DB)]
  S --> Ps[(Settlement DB)]
  E --> Pe[(Event DB)]
```

### 4.5 Outbox + Debezium Reliability Model

Each emitting service:
1. writes business state and `outbox_event` in one DB transaction
2. Debezium connector captures outbox row
3. EventRouter publishes to Kafka topic from outbox `topic` field
4. downstream consumers process asynchronously

Benefits:
- avoids lost events between DB write and publish
- gives replayable, inspectable event records
- keeps producer transaction boundaries clear

### 4.6 Sync vs Async Boundaries
- **Sync (API/gRPC)**: command entrypoints where immediate response is required
- **Async (Kafka events/commands)**: cross-service state propagation and workflow progression

This keeps critical request paths responsive while preserving decoupled downstream processing.

### 4.7 Persistence and Data Integrity
- PostgreSQL per service
- JPA entities/repositories for domain persistence
- Flyway migrations for key domain/outbox tables
- unique constraints/idempotency guards in critical write paths

---

## 5) Architecture Patterns Demonstrated

### Clean Architecture
- application services depend on domain ports/interfaces
- infra adapters implement those ports (DB/Kafka/outbox)

### DDD
- explicit aggregates and lifecycle rules (e.g., pool definitions, workflow models)
- bounded contexts with clear ownership

### Saga Pattern
- wagering flow tracks in-flight state and compensations
- wallet debit/pool registration outcomes drive saga transitions

### Kafka EDA
- canonical topics and typed event envelopes
- consumer groups per bounded-context responsibility

### Outbox + CDC Debezium
- transactional outbox table
- connector manifests per emitter service
- event publication decoupled from request thread

### JPA + PostgreSQL
- entity-driven persistence model
- transactional boundaries managed in service layer

---

## 6) What To Emphasize In Presentation

1. **Business value**: complete betting lifecycle, not isolated APIs.
2. **Reliability**: outbox + Debezium prevents event loss in distributed flow.
3. **Traceability**: request/ticket/bet/pool/settlement identifiers across DB and Kafka.
4. **Scalability path**: event-driven decoupling with bounded contexts.
5. **MVP discipline**: bounded scope, reproducible runbooks, observable runtime.

---

## 7) Suggested Slide Structure

1. Problem and context (horse-racing lifecycle complexity)
2. MVP objective and success criteria
3. Feature scope (products + lifecycle steps)
4. Architecture overview (services + Kafka + DB-per-service)
5. Reliability design (outbox + Debezium + DLQ)
6. End-to-end flow walkthrough (place bet -> payout)
7. Demo evidence and observability view
8. Post-MVP roadmap

---

## 8) Handy Runtime Commands (Demo Support)

```bash
# Full runtime verification
./scripts/verify_runtime_mvp.sh

# Seven-product showcase
./scripts/run_mvp_showcase_products.sh

# Live presentation view (DB + Kafka + connectors)
./scripts/mvp_presentation_view.sh --int001
```

