
# Event Info Service — Service-Level Design (Updated)

**Role:** Read-optimized gateway that aggregates race lifecycle, pools, and settlement results for all customer channels (web, mobile, retail).

## Inputs (Kafka)
- Active catalog inputs:
  - `RaceOpened` (Event Service)
  - `RaceResultPublished`, `RaceResultCorrected` (Event Service)
  - `BetPlaced`, `BetRegistered` (Wagering/Pool)
  - `DividendDeclared` (Dividend Service)
  - `SettlementCompleted` (Settlement Service)
  - `RollBetCompleted` (Orchestrator Service)
- Additional events mentioned in design notes (for example `RaceClosed`, `HorseScratched`, `PoolTotalsUpdated`, `RaceResultPublished`, `TicketUpdated`) are planned/non-canonical until added to `docs/contracts/events/event-catalog.yaml`.

## Outputs
- **REST API** per `docs/specs/openapi/event-info-service.openapi.yaml` (canonical current contract).
  - Canonical base path: `/api/v1/event-info`
  - Active endpoints:
    - `GET /api/v1/event-info/races`
    - `GET /api/v1/event-info/races/{raceId}`
- Public projection cache updated from Kafka streams.
- GraphQL/SSE are planned and not part of the active canonical contract set.

## Message Name & Schema References
This document aligns to **actual message names** and **protobuf schemas** included in:
- `common-proto/src/main/proto/com/zero/events/race/v1/*.proto` (race lifecycle)
- `common-proto/src/main/proto/com/zero/events/pool/v1/*.proto` (pool and registration events)
- `common-proto/src/main/proto/com/zero/events/dividend/v1/*.proto` (dividends)
- `common-proto/src/main/proto/com/zero/events/settlement/v1/*.proto` (settlement outcomes)
- `common-proto/src/main/proto/com/zero/events/ticket/v1/*.proto` (ticket status)

## Delivery & Retry
- **At-least-once** consumption using Kafka Streams with **exactly-once-v2 processing** for projections (idempotent updates using `(entityId, version)`).
- Rebuild projections on startup by replaying topics from earliest (or compacted changelogs).
- Bad messages are sent to `eventinfo.dlq` with headers: `x-error`, `x-offset`, `x-topic`.

## Planned Real-Time Interfaces
- GraphQL and SSE are planned interfaces for future phases.
- They are not currently part of `docs/specs/openapi/event-info-service.openapi.yaml` and should not be treated as active contracts.

## Caching & Consistency
- Race and pool entities use **versioned snapshots**. Updates with **older version** are discarded.
- Result/dividend records are **append-only** with a `declaredAt` timestamp; rectifications carry `revision` field.

## Security
- Read scopes: `read:event-info`, rate-limited per IP/account.
- PII removed from public race endpoints.
