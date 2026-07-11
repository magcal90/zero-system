# pool-service Overview

## Responsibilities
- Own pool acceptance, accepted-bet registration, pool totals, and final pool
  snapshot truth.
- Remain separate from Settlement; Pool is the pre-result aggregation boundary.
- Maintain compatibility with canonical contracts and schemas.

## APIs
- Canonical API catalog: [OpenAPI specs](../../specs/openapi/README.md)
- [POOL-SERVICE.md](../POOL-SERVICE.md)

## Data Ownership
- Owns pool registration state, aggregation totals, and authoritative pool
  snapshots.
- Does not own payout application or wallet credit orchestration.

## Events Produced
- See [event-catalog.yaml](../../contracts/events/event-catalog.yaml).
- Pool acceptance and snapshot facts must remain governed contract events.

## Events Consumed
- See [event-catalog.yaml](../../contracts/events/event-catalog.yaml).

## Data Stores
- Refer to service implementation and [database design notes](../../design/data/database.md).

## Operational Notes
- Follow [EVENT-GOVERNANCE.md](../../contracts/events/EVENT-GOVERNANCE.md) and [GOVERNANCE.md](../../GOVERNANCE.md).
- Read [service modularization and event strategy plan](../../plans/service-modularization-and-event-strategy-plan.md) before changing pool decision transport or Pool/Settlement ownership.
