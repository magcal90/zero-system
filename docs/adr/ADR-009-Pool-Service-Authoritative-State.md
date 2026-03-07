# ADR-009: Retain Pool Service as Authoritative State Store

## Status
Accepted

## Context
- A proposal suggested removing the dedicated Pool Service and treating Kafka as the single source of truth for bets and pool totals.
- Pool calculations (approximate dividends, liability checks, commission handling) require transactional consistency and domain logic that spans multiple bets within the same race.
- Kafka provides durable event streams but does not enforce invariants, ordering guarantees within partitions, or ad-hoc queries needed by settlement and dividend services.
- Existing downstream services (Settlement, Dividend, Roll Bet Orchestrator) rely on Pool Service APIs to retrieve the latest state synchronously.

## Decision
- **Keep the Pool Service** as the canonical aggregator for pool balances, dividends, liabilities, and validations.
- Kafka remains the **transport for immutable events**, not the system of record; Pool Service persists state in its database and publishes events/outbox entries to Kafka.
- Remove the separate Bet Ledger Service concept to avoid duplicating state; Pool Service exposes read models required by other domains.
- Settlement and Dividend services continue to fetch authoritative data via gRPC, while subscribing to Kafka updates for projection updates.

## Consequences
- Ensures pool math and regulatory rules live in a single bounded context with ACID-backed persistence.
- Downstream consumers gain both real-time events and consistent query interfaces without reimplementing aggregation logic.
- Operational recovery is simplified: replaying Kafka rebuilds projections, but the Pool database remains the primary record.
- Engineering focus stays on hardening one source of truth instead of synchronising multiple stores.

## References
- `docs/architecture/ARCHITECTURE.md` — Pool service responsibilities.
- `docs/design/diagrams/services/pool-to-dividend-to-settlement.puml` — Interaction overview across pool, dividend, settlement services.
- `docs/design/roll-bet.md` — Dependence on pool state during reinvestment.
- `common-proto/src/main/proto/com/zero/services/v1/pool.proto` — Canonical interface for pool queries and updates.
