
# Event Info Service — Service-Level Design (Updated)

**Role:** Read-optimized gateway that aggregates race lifecycle, pool, dividend, and settlement facts into a race-centric read model for customer-facing channels.

## Inputs (Kafka)
- Active catalog inputs:
  - `RaceOpened` (Event Service)
  - `RaceResultPublished`, `RaceResultCorrected` (Event Service)
  - `BetPlaced`, `BetRegistered` (Wagering/Pool)
  - `DividendDeclared` (Dividend Service)
  - `SettlementCompleted` (Settlement Service)
  - `RollBetCompleted` (Orchestrator Service)
- Additional events mentioned in design notes (for example `RaceClosed`, `HorseScratched`, `PoolTotalsUpdated`, `RaceResultPublished`, `TicketUpdated`) are planned/non-canonical until added to `docs/contracts/events/event-catalog.yaml`.
- Current implementation consumes these topics through `KafkaEventInfoListener` using Spring Kafka listeners plus envelope/payload validation. It is not implemented as a Kafka Streams topology today.

## Outputs
- **REST API** per `docs/specs/openapi/event-info-service.openapi.yaml` (canonical current contract).
  - Canonical base path: `/api/v1/event-info`
  - Active endpoints:
    - `GET /api/v1/event-info/races`
    - `GET /api/v1/event-info/races/{raceId}`
- The current query surface is the race read model exposed by `RaceInfoController`.
- GraphQL/SSE are planned and not part of the active canonical contract set.

## Message Name & Schema References
This document aligns to **actual message names** and **protobuf schemas** included in:
- `common-proto/src/main/proto/com/zero/events/race/v1/*.proto` (race lifecycle)
- `common-proto/src/main/proto/com/zero/events/pool/v1/*.proto` (pool and registration events)
- `common-proto/src/main/proto/com/zero/events/dividend/v1/*.proto` (dividends)
- `common-proto/src/main/proto/com/zero/events/settlement/v1/*.proto` (settlement outcomes)
- `common-proto/src/main/proto/com/zero/events/ticket/v1/*.proto` (ticket status)

## Delivery & Retry
- **At-least-once** consumption through Spring Kafka listeners with application-level validation before projection updates.
- Projection updates are handled in the application service and persisted through the service data-access layer.
- Current error handling is log-and-drop on deserialization/processing failure in the listener; a dedicated `eventinfo.dlq` handling path is not implemented in the current modules.

## Planned Real-Time Interfaces
- GraphQL and SSE are planned interfaces for future phases.
- They are not currently part of `docs/specs/openapi/event-info-service.openapi.yaml` and should not be treated as active contracts.

## Caching & Consistency
- The current model is a persisted read-side projection updated from validated upstream events.
- Race status, pool totals, dividends, and settlement totals are projected into the race view model surfaced by the REST API.

## Security
- Read scopes: `read:event-info`, rate-limited per IP/account.
- PII removed from public race endpoints.
