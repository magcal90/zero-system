# ADR-001: Events and Outbox Strategy

## Status
Accepted

## Context
The Zero Project betting system is event-driven. Core workflows (Place Bet, Settle Race, Credit Payout) depend on reliable event publishing across multiple services (Wagering, Wallet, Pool, Settlement).

Challenges:
- Database writes and event publishing must be **atomic**.
- Preventing lost events (write succeeds but event not published).
- Avoiding duplicate or out-of-order event delivery.
- Ensuring events are **auditable and replayable** for regulators.

## Decision
We will implement the **Transactional Outbox Pattern**:
- Each service writes domain events into a local `outbox_events` table in the same transaction as business state.
- A background worker reads from the outbox and publishes to Kafka.
- Kafka events are serialized from the governed JSON/YAML contract set under `docs/contracts/events/`. Protobuf remains only for approved gRPC APIs and legacy compatibility during migration.
- Kafka will be the **system of record for events**; services maintain materialized projections (CQRS).

## Consequences
- ✅ Strong consistency between DB state and published events.
- ✅ Events can be replayed from Kafka for rebuilding projections.
- ✅ Protobuf schemas guarantee contract stability.
- ❌ Slight increase in write path latency (outbox processing).
- ❌ More infra complexity (Kafka, outbox processors, monitoring).

## Alternatives Considered
- **Publish directly to Kafka in transaction boundary**:
    - + Simpler, faster.
    - - Two-phase commit complexity, risk of lost events.
- **Best-effort event publishing (no outbox)**:
    - + Less infra.
    - - Unacceptable reliability risks.
