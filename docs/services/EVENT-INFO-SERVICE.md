
# Event Info Service — Service-Level Design (Updated)

**Role:** Read-optimized gateway that aggregates race lifecycle, pools, and settlement results for all customer channels (web, mobile, retail).

## Inputs (Kafka)
- `RaceOpened`, `RaceClosed`, `HorseScratched` (Event Service)
- `PoolTotalsUpdated`, `PoolAbandoned` (Bet Pool Service)
- `RaceResultPublished`, `DividendDeclared` (Settlement Service)
- `TicketUpdated` (Wagering — for account views)

## Outputs
- **GraphQL API** (queries) and **SSE** (subscriptions) for real-time UI.
- Public projection cache updated from Kafka streams.

## Message Name & Schema References
This document aligns to **actual message names** and **protobuf schemas** included in:
- `schemas/event.proto` (race lifecycle)
- `schemas/pool.proto` (pool metrics)
- `schemas/settlement.proto` (results/dividends)
- `schemas/ticket.proto` (ticket status)

## Delivery & Retry
- **At-least-once** consumption using Kafka Streams with **exactly-once-v2 processing** for projections (idempotent updates using `(entityId, version)`).
- Rebuild projections on startup by replaying topics from earliest (or compacted changelogs).
- Bad messages are sent to `eventinfo.dlq` with headers: `x-error`, `x-offset`, `x-topic`.

## GraphQL + SSE Contract (excerpt)
- **Query:** `race(id)` → { id, status, localStartTime, runners[] }
- **Query:** `pool(id)` → { id, raceId, status, totals, favorite }
- **Subscription (SSE):** `/sse/races/{raceId}` pushes `RaceOpened/Closed`, `RaceResultPublished` deltas
- **Subscription (SSE):** `/sse/tickets/{accountId}` pushes `TicketUpdated`

## Caching & Consistency
- Race and pool entities use **versioned snapshots**. Updates with **older version** are discarded.
- Result/dividend records are **append-only** with a `declaredAt` timestamp; rectifications carry `revision` field.

## Security
- Read scopes: `read:event-info`, rate-limited per IP/account.
- PII removed from public race endpoints.
