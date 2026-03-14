# ADR-009: Retain Pool Service as Authoritative State Store

## Status
Accepted

## Context
- A proposal suggested removing the dedicated Pool Service and treating Kafka as the single source of truth for bets and pool totals.
- Pool calculations (approximate dividends, liability checks, commission handling) require transactional consistency and domain logic that spans multiple bets within the same race.
- Kafka provides durable event streams but does not enforce invariants, ordering guarantees within partitions, or ad-hoc queries needed by settlement and dividend services.
- Downstream services need authoritative pool facts, but not all of those interactions are true synchronous decision boundaries.

## Decision
- **Keep the Pool Service** as the canonical aggregator for pool balances, dividends, liabilities, and validations.
- Kafka remains the **transport for immutable events**, not the system of record; Pool Service persists state in its database and publishes events/outbox entries to Kafka.
- Remove the separate Bet Ledger Service concept to avoid duplicating state; Pool Service exposes read models required by other domains.
- Settlement and Dividend services should prefer Kafka-fed projections or replicated read models for downstream pool state consumption.
- Synchronous pool queries are permitted only where a caller must make an immediate authoritative decision and cannot safely proceed under eventual consistency.

## Consequences
- Ensures pool math and regulatory rules live in a single bounded context with ACID-backed persistence.
- Downstream consumers gain real-time events and can build consistent local projections without reimplementing aggregation logic.
- Operational recovery is simplified: replaying Kafka rebuilds projections, but the Pool database remains the primary record.
- Engineering focus stays on hardening one source of truth instead of synchronising multiple stores.

## References
- `docs/architecture/ARCHITECTURE.md` — Pool service responsibilities.
- `docs/design/diagrams/services/pool-to-dividend-to-settlement.puml` — Interaction overview across pool, dividend, settlement services.
- `docs/design/roll-bet.md` — Dependence on pool state during reinvestment.
- `common-proto/src/main/proto/com/zero/services/v1/pool.proto` — Legacy synchronous interface reference; use only where the decision-boundary rule is satisfied.
