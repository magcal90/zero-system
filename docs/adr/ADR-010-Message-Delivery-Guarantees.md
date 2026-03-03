
# ADR-010: Message Delivery Guarantees, Idempotency, and Topic Conventions

**Status:** Accepted  
**Date:** 2025-10-19

## Context
Zero Project microservices rely on Kafka for async commands and events across Wallet, Wagering, Pool, Settlement, Event Info, Notification, and Orchestrator. We need consistent delivery guarantees, idempotency rules, and topic naming to enable safe evolution and reproducible E2E behaviors.

## Decision

### Delivery Guarantees
- **Exactly-once (logical)** for money movements and workflow steps: realized via
    - *At-least-once* consumer semantics + **idempotent handlers** keyed by `IdempotencyKey` (or `(entityId, version)` for projections).
    - **Outbox pattern** for publishing events atomically with DB state changes.
- **At-least-once** for domain facts (e.g., ticket updates, race results).
- **Best-effort** for non-critical notifications where duplicates are tolerable.

### Idempotency
- Mutating commands/events must carry an `IdempotencyKey` or a natural key ensuring dedupe: e.g. Wallet `(walletId, idem.source:idem.reference_id)`, Workflow `(workflowInstanceId, stepId)`, Streams `(entityId, version)`.
- Duplicates must be **no-op**.

### Outbox Pattern
- Producers persist messages to an **outbox table** in the same transaction as state changes. A relay publishes to Kafka and marks the row delivered.
- Relays retry indefinitely; alert if lag > 5 minutes.

### Topic Naming
- `zero.<service>.<type>.<vN>` where:
    - `<service>`: `wallet|wagering|pool|settlement|event|eventinfo|dividend|notification|orchestrator|fileproc|webpub|audit`
    - `<type>`: `cmd|evt|pub` (command, event, public-broadcast)
    - `<vN>`: `v1`, `v2`, ...
- Examples: `zero.wallet.cmd.v1`, `zero.wallet.evt.v1`, `zero.notification.evt.v1`

### Partitions & Keys
- Preserve entity ordering using the partition key:
    - Wallet: `walletId`
    - Ticket: `ticketId` or `accountId`
    - Race/Pool: `raceId` / `poolId`
- Replication ≥ 3, Min ISR ≥ 2.

### ACL & Security
- Topic-level ACLs by service account.
- mTLS + SASL/OAUTHBEARER to Kafka.
- No PII in keys; encrypt sensitive payloads at rest.

## Consequences
- Logical exactly-once without broker transactions using Outbox + idempotency.
- Topic versioning supports additive evolution; breaking changes staged via `v2`.
- Clear partitioning simplifies debugging and state reconstruction.

## Alternatives Considered
- Broker transactions (EOS) for all producers — rejected for complexity; not required beyond Wallet-like critical paths.
- Global exactly-once — unnecessary; apply logically where needed.
