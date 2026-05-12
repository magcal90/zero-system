# Architecture And Bounded Contexts

## Core Direction

Zero should remain event-driven and service-oriented, but should reduce
unnecessary deployable sprawl where capabilities do not need their own runtime.

The current planning direction is the hybrid model in:

- `docs/plans/service-modularization-and-event-strategy-plan.md`

That plan preserves:

- independent core domains
- Kafka + Outbox + Debezium
- gRPC for immediate cross-service decisions
- direct application interfaces for same-deployable module calls

## Boundaries That Must Stay Clear

The most important strong boundaries are:

- `wagering-service`
- `settlement-service`

The wider core also keeps:

- `wallet-service`
- `pool-service`
- `event-service`

Pool and Settlement must remain separate bounded contexts:

- Pool handles acceptance, aggregation, totals, odds estimation, and snapshots.
- Settlement handles dividends, bet matching, payouts, refunds, and wallet credit
  requests.

## Communication Rule

Use:

- gRPC for synchronous decisions across services
- application interfaces for immediate decisions inside one deployable
- internal handlers for local reactions
- Outbox + Kafka for durable facts other services must observe

Canonical supporting docs:

- `docs/architecture/ARCHITECTURE.md`
- `docs/adr/ADR-007-gRPC-Service-Contracts.md`
- `docs/adr/ADR-010-Message-Delivery-Guarantees.md`
- `docs/adr/ADR-018-cdc-outbox-standard.md`

## Architectural Caution

Not every descriptive architecture document reflects the latest target state.
Use governance plus ADRs plus active plans to resolve ambiguity.

