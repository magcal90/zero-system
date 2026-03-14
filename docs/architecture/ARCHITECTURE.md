# Architecture — Zero Project (Cloud Native)
...
# System Architecture

This document describes the **high-level architecture** of the Zero Project Horse Racing System.  
It explains the system’s structure, guiding principles, and microservice boundaries.

---

## 1. Architectural Principles
- **Clean Architecture / Hexagonal** – business rules isolated from frameworks.
- **Domain-Driven Design (DDD)** – bounded contexts, ubiquitous language.
- **Microservices** – independent deployable units aligned with business domains.
- **Event-Driven** – asynchronous communication via Kafka.
- **Cloud-Native** – containerized, scalable, resilient services.
- **Immutable Events** – all business state changes are captured as events.

---

## 2. Core Microservices
The system consists of domain services aligned with betting operations:

- **Sale Terminal Service** → Handles customer interaction (REST APIs).
- **Wagering Service** → Validates and accepts bets.
- **Pool Service** → Acts as both bet record keeper (write model) and pool aggregation engine (read model) in a CQRS-style fusion; calculates odds and publishes pool updates.
- **Event Service** → Manages races and pool lifecycle.
- **Event Info Service** → Publishes real-time race info, odds, results.
- **Wallet Service** → Manages customer funds, debits/credits.
- **Settlement Service** → Calculates dividends, distributes payouts.
- **Account Sale Service** → Manages accounts and sales reporting.

---

## 3. Event-Driven Services
Support services that handle background workflows:

- **Event Processor Service** → Consumes Kafka events, triggers actions.
- **File Processing Service** → Transfers files (FTP/SFTP).
- **Notification Service** → Sends SMS, email, webhook updates.
- **Web Publisher Service** → Publishes live updates to web frontends.
- **Workflow Orchestrator** → Coordinates multi-step async flows.
- **Data Sync Service** → Pushes results to external/internal systems.
- **Logging & Monitoring** → Observability, audits, and compliance.

---

## 4. Communication Patterns
- **REST API** → Exposed only at the system boundary for bettors/operators (Sales Terminals, Online App). These HTTP endpoints act as the facade into the platform.
- **gRPC (Protobuf)** → Used only for true synchronous decision boundaries where the caller must know immediately whether the operation may proceed.
- **Kafka Events** → Domain event streams use governed typed topics (`zero.<service>.<type>.v<schemaVersion>`) for asynchronous business state propagation, workflows, and read models. Active contracts are defined in `docs/contracts/events/event-catalog.yaml`.
- **Debezium + Outbox** → The default cross-service propagation path for business facts. Services persist business state and outbox rows atomically, then Debezium publishes the resulting JSON event to Kafka.

The practical rule is:

- business state propagation = asynchronous
- decision boundaries = synchronous

Services should avoid synchronous service-to-service fetches when a projection, cache, or replicated event-fed view is sufficient.

---

## 5. Bounded Contexts
- **Betting Context** → Wagering, Pools, Settlement.
- **Account Context** → Accounts, Wallets.
- **Event Context** → Race lifecycle, Event Info.
- **Integration Context** → File Processing, Notifications, Web Publishing.

Relationships between contexts are described in `CONTEXT-MAP.md`.

---

## 6. Deployment View
- Deployed as **Docker containers** orchestrated in **Kubernetes**.
- Services are stateless where possible; stateful data in Oracle DB + Redis cache.
- Kafka cluster for event backbone.
- Monitoring via Prometheus + Grafana, logs via ELK stack.

---

## 7. Quality Attributes
- **Scalability** → Horizontal scaling of microservices.
- **Resilience** → Circuit breakers, retries, compensating transactions.
- **Security** → LDAP / Azure AD authentication, TLS everywhere.
- **Auditability** → Immutable events and audit logs for every transaction.
- **Compliance** → Must align with regulatory betting rules.

---

## 8. References
- [CONTEXT-MAP.md](../design/architecture/CONTEXT-MAP.md) – DDD context mapping.
- [event-flow.md](../design/events/flows/event-flow.md) – Kafka event flows.
- [bet-rules.md](../design/domain/rules/bet-rules.md) – Betting rule
