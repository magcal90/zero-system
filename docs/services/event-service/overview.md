# event-service Overview

## Responsibilities
- Own race meeting lifecycle, race status transitions, scratch handling, pool
  lifecycle coordination, and race-result publication.
- Maintain compatibility with canonical contracts and schemas.

## APIs
- Canonical API catalog: [OpenAPI specs](../../specs/openapi/README.md)
- [EVENT-SERVICE.md](../EVENT-SERVICE.md)

## Data Ownership
- Owns meeting, race, runner, pool-reference, and official result lifecycle
  state.
- Downstream services consume lifecycle facts instead of inventing their own
  race truth.

## Events Produced
- See [event-catalog.yaml](../../contracts/events/event-catalog.yaml).

## Events Consumed
- See [event-catalog.yaml](../../contracts/events/event-catalog.yaml).

## Data Stores
- Refer to service implementation and [database design notes](../../design/data/database.md).

## Operational Notes
- Follow [EVENT-GOVERNANCE.md](../../contracts/events/EVENT-GOVERNANCE.md) and [GOVERNANCE.md](../../GOVERNANCE.md).
