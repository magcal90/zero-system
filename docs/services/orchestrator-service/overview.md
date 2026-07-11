# orchestrator-service Overview

## Responsibilities
- Own explicit roll-bet workflow orchestration in the current implementation.
- Maintain compatibility with canonical contracts and schemas.
- Current implementation scope is roll-bet workflow state management plus emission of roll-bet continuation/completion events.

## APIs
- Canonical API catalog: [OpenAPI specs](../../specs/openapi/README.md)
- [WORKFLOW-ORCHESTRATOR-SERVICE.md](../WORKFLOW-ORCHESTRATOR-SERVICE.md)

Current implementation detail:
- REST endpoints exist for start, record-leg, fail, get-by-id, and list-by-status workflow operations.

## Events Produced
- See [event-catalog.yaml](../../contracts/events/event-catalog.yaml).

Current implementation detail:
- the service publishes `roll-bet.continued.v1` and `roll-bet.completed.v1` from workflow domain transitions.

## Events Consumed
- See [event-catalog.yaml](../../contracts/events/event-catalog.yaml).

Current implementation detail:
- the Kafka listener currently consumes `roll-bet.placed.v1` from wagering events and initializes workflow state from that payload.

## Data Stores
- Refer to service implementation and [database design notes](../../design/data/database.md).

## Data Ownership
- Owns workflow progression state for the orchestration use cases it explicitly
  supports.
- It should not grow into a generic event-processor service without a bounded
  responsibility and a specific design decision.

## Operational Notes
- Follow [EVENT-GOVERNANCE.md](../../contracts/events/EVENT-GOVERNANCE.md) and [GOVERNANCE.md](../../GOVERNANCE.md).
- Broader operational orchestration scenarios referenced in the service-level design are still planned rather than implemented in the current modules.
