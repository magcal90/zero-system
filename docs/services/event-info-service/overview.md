# event-info-service Overview

## Responsibilities
- Own event-info-service business capabilities within Zero System.
- Maintain compatibility with canonical contracts and schemas.
- Current implementation scope is a race-centric read model exposed over REST and updated from upstream event streams.

## APIs
- Canonical API catalog: [OpenAPI specs](../../specs/openapi/README.md)
- [EVENT-INFO-SERVICE.md](../EVENT-INFO-SERVICE.md)

Current implementation detail:
- the active controller exposes `GET /api/v1/event-info/races` and `GET /api/v1/event-info/races/{raceId}`.

## Events Produced
- See [event-catalog.yaml](../../contracts/events/event-catalog.yaml).

## Events Consumed
- See [event-catalog.yaml](../../contracts/events/event-catalog.yaml).

Current implementation detail:
- the listener consumes event, pool, settlement, wagering, dividend, and orchestrator topics, then updates the race projection model.

## Data Stores
- Refer to service implementation and [database design notes](../../design/data/database.md).

## Operational Notes
- Follow [EVENT-GOVERNANCE.md](../../contracts/events/EVENT-GOVERNANCE.md) and [GOVERNANCE.md](../../GOVERNANCE.md).
- The service-level doc [EVENT-INFO-SERVICE.md](../EVENT-INFO-SERVICE.md) distinguishes the current listener-based projection model from broader planned GraphQL/SSE and Kafka Streams-style extensions.
