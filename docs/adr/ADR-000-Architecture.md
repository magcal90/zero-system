# ADR-000: Adopt Microservices with Event-Driven Architecture

## Status

✅ **Accepted**

## Context

The Zero Project betting platform must meet demanding functional and non-functional requirements:

* **Performance:** Sustain >10,000 bet transactions per second.
* **Scalability:** Each domain (Wallet, Wagering, Pool, Settlement, Event) must scale independently.
* **Reliability:** Ensure at-least-once processing and idempotent event handling.
* **Auditability:** Support full replay and regulatory traceability of bet lifecycle events.
* **Extensibility:** Allow future expansion for new channels, UIs, and products.

The system must be architected to support **front-end and API expansion** without redesigning backend services.
Planned future components include:

* **API Gateway** – unified external interface with routing, throttling, authentication (e.g., Spring Cloud Gateway / Kong / NGINX).
* **Betting UI (Retail/Web/Mobile)** – user-facing interface for bet placement and ticket management.
* **Race Operations Console** – internal web UI for race and pool management (administration).
* **Race Info Portal** – public website providing real-time race info, results, and dividends.
* **Commingling Adapter** – integration layer for cross-operator pool merging and foreign odds feeds.

A monolithic or tightly coupled architecture would restrict these evolutions.

---

## Decision

Adopt a **microservices architecture** with **event-driven communication** as the system backbone.

### Core Principles

* **Spring Boot** microservices aligned to **DDD bounded contexts.**
* **Apache Kafka** as event backbone for domain/integration events.
* **CQRS + Outbox Pattern** for write/read separation and reliable publishing.
* **Database per service** for data autonomy.
* **API Gateway** for external access and routing.
* **OpenTelemetry** for distributed tracing and observability.

---

## Database Strategy

### 1. **Database per Service (Bounded Context Isolation)**

* Each microservice owns its own **schema or physical database**.
* No cross-service foreign keys or direct joins — communication only via events or APIs.
* Example:

  * `wallet_db` → Wallet Service (transactions, balances)
  * `wagering_db` → Wagering Service (bets, tickets)
  * `pool_db` → Bet Pool Service (pool totals, odds)
  * `settlement_db` → Settlement Service (dividends, payout records)
  * `event_db` → Event Service (race, pool lifecycle)

This ensures strong **encapsulation**, **independent scaling**, and easier **data migration** per domain.

### 2. **Transactional Integrity**

* Within a service: use **ACID** transactions.
* Across services: use **eventual consistency** via **Kafka events** and **Sagas**.
* Critical sequences (e.g., bet placement) handled with **Saga orchestration**:

  * Debit wallet → Register bet in pool → Confirm, or compensate only after explicit rejection or reconciled timeout recovery.

### 3. **Read Models and CQRS Projections**

* **Event Info Service** and **Data Sync Service** maintain **read-only projections** by subscribing to events.
* These projections may use **optimized stores** (e.g., Redis, Elasticsearch, or Postgres materialized views).

### 4. **Event Sourcing and Audit**

* Settlement and Wallet services may optionally adopt **event sourcing** for immutable audit trails.
* Events stored both in Kafka and persisted in append-only tables for compliance replay.

### 5. **Data Replication and Analytics**

* Aggregated, non-transactional data replicated to a **central analytics database or data warehouse** (e.g., Postgres, Snowflake, or BigQuery).
* Replication done through the **Data Sync Service** via Kafka or CDC.

---

## Consequences

| ✅ Benefits                                        | ⚠️ Trade-offs                                     |
| ------------------------------------------------- | ------------------------------------------------- |
| Independent scaling and deployment                | Operational complexity (Kafka, K8s, multiple DBs) |
| Seamless UI/API expansion                         | Requires strong API governance                    |
| Regulatory-grade auditability                     | More infrastructure components                    |
| Event-sourced data replay                         | Event schema management discipline                |
| Enables commingling and multi-channel integration | Cross-service debugging harder                    |

---

## Future Considerations

1. **API Gateway Integration**

  * Implement unified gateway layer for external clients and UIs.
  * Centralized authentication, rate limiting, and routing to microservices.
  * Possible tools: Spring Cloud Gateway, Kong, or NGINX Controller.

2. **Frontend Channels**

  * **Betting UI:** Progressive web app (PWA) or mobile app consuming Wagering and Wallet APIs.
  * **Operations UI:** Internal admin portal consuming Event and Settlement APIs.
  * **Public Web Portal:** Race info, results, dividends, and commingling data served via Event Info Service.

3. **Commingling**

  * Add Commingling Adapter microservice for external tote integration.
  * Utilize asynchronous settlement alignment via Kafka (`ForeignDividendDeclared`, `CommingledPoolUpdated`).

4. **Security and Access Control**

  * Centralized identity via OAuth2/OpenID Connect.
  * Gateway enforces scopes and rate limits per client type (operator, bettor, partner).

---

## Related ADRs

* ADR-001: Use Kafka as Event Backbone
* ADR-002: Implement Outbox Pattern
* ADR-003: Adopt CQRS and Event Sourcing
* ADR-004: Database per Service Pattern
* ADR-005: Introduce API Gateway and Unified Front-End Access
