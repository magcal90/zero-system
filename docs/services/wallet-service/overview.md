# wallet-service Overview

## Responsibilities
- Own wallet balance and immutable ledger truth.
- Handle debit, credit, refund, and compensation behavior with idempotent
  posting semantics.
- Maintain compatibility with canonical contracts and schemas.

## APIs
- Canonical API catalog: [OpenAPI specs](../../specs/openapi/README.md)
- [WALLET-SERVICE.md](../WALLET-SERVICE.md)

## Data Ownership
- Owns wallet records, ledger postings, and money-movement idempotency state.
- Does not delegate financial source-of-truth state to wagering or settlement.

## Events Produced
- See [event-catalog.yaml](../../contracts/events/event-catalog.yaml).
- Wallet result facts are durable cross-service facts and must stay governed.

## Events Consumed
- See [event-catalog.yaml](../../contracts/events/event-catalog.yaml).
- Current command/event choreography remains authoritative until the planned
  synchronous decision surface is implemented.

## Data Stores
- Refer to service implementation and [database design notes](../../design/data/database.md).

## Operational Notes
- Follow [EVENT-GOVERNANCE.md](../../contracts/events/EVENT-GOVERNANCE.md) and [GOVERNANCE.md](../../GOVERNANCE.md).
- Read [service modularization and event strategy plan](../../plans/service-modularization-and-event-strategy-plan.md) before changing debit decision transport.
