# ADR-004B: Database per Service Pattern

## Status

✅ **Accepted**

## Context

Zero Project follows a **microservices architecture** (ADR-000) where each bounded context—such as Wallet, Wagering, Pool, Settlement, and Event—must be independently deployable, scalable, and testable. A shared monolithic database would create tight coupling, deployment risk, and complex dependency management between domains.

## Decision

Each microservice owns its **own database schema and persistence layer**, enforcing **data sovereignty**. Cross-service data exchange occurs only via **events (Kafka)** or **queries through read-only projections (CQRS)**.

### Key Principles

1. **Private Data Ownership**

    * Each service manages its data model independently (e.g., Wallet, Bet, Pool).
    * No other service directly modifies or queries its tables.

2. **Communication**

    * **Async via Kafka events** (ADR-001, ADR-010) for integration.
    * **Sync via gRPC** (ADR-007) for necessary reads with strict contracts.

3. **Schema Design**

    * Optimized per domain; minimal foreign keys referencing external services.
    * Natural or surrogate keys for correlation (e.g., `walletId`, `ticketId`, `raceId`).

4. **Data Replication & CQRS**

    * Read-optimized projections maintained in Event Info or reporting databases.
    * Event sourcing possible for audit or replay (ADR-017).

5. **Consistency Model**

    * **Eventual consistency** between services; no distributed transactions.
    * Outbox pattern (ADR-001) guarantees atomic DB and event state.

6. **Backups & Recovery**

    * Each service handles its own PITR (point-in-time recovery) strategy.
    * Cross-service reconciliation done via event replay and audit trails.

7. **DB Technology Choice**

    * Default: **PostgreSQL** for OLTP.
    * Future: domain-specific databases allowed (e.g., Timescale for metrics, Mongo for caching projections) if justified.

8. **Naming & Versioning**

    * Schema prefix per service: `wallet_`, `wager_`, `pool_`, etc.
    * Flyway/Liquibase migrations versioned with service code (ADR-015).

## Consequences

**Benefits**

* ✅ Enables independent scaling and schema evolution.
* ✅ Enforces clean bounded contexts and ownership.
* ✅ Simplifies rollback and testing per service.

**Trade-offs**

* ⚠️ Requires well-defined events to propagate data between services.
* ⚠️ Complex read aggregation; needs projections (handled by Event Info Service).
* ⚠️ Eventual consistency must be tolerated at UI and integration levels.

## Implementation Notes

* Maintain migration scripts under each module: `/src/main/resources/db/migration`.
* CI enforces schema diff checks.
* Database credentials and connections configured per service (Vault-managed).
* Use UUIDs for global correlation across services.

## Alternatives Considered

* **Shared Database:** Simpler at start, but introduces coupling and migration risk; rejected.
* **Federated DB Queries (Cross Joins):** Violates data ownership; rejected.

## Related ADRs

* ADR-000: Microservices with Event-Driven Architecture
* ADR-001: Events and Outbox Strategy
* ADR-007: gRPC Service Contracts for Internal Calls
* ADR-010: Message Delivery Guarantees
* ADR-012: Observability, Logging, and Distributed Tracing
* ADR-015: Configuration and Deployment Strategy
* ADR-017: Compliance and Audit Policy
