
# EVENT-SERVICE.md

> Zero Project · **System of Record for Meetings, Races, Runners & Pools** · Clean/Hexagonal · DDD · Kafka · CQRS

## 1) Purpose & Scope
The **Event Service** is the authoritative source for **race meetings, races, runners, and pool lifecycle**.  
It publishes lifecycle events consumed by Wagering, Pool, Settlement, Sale Terminal, and Event Info services.

## 2) Architecture
- **Hexagonal**: domain (Meeting, Race, Runner, PoolRef, LifecyclePolicy), application (OpenRace, CloseRace, ScratchRunner, PublishResult), adapters (REST admin, Kafka).  
- **DDD Aggregates**: `Meeting`, `Race` (owns `PoolRef` & `Runner` refs).  
- **CQRS**: writes via admin commands (HTTP/Kafka) → publishes lifecycle events; read endpoints for operator consoles.  
- **Clocks**: stores `localStartTime` and `operatorStartTime` (design §62).

## 3) Responsibilities
- Create/manage meetings, races, and pools; maintain statuses.  
- Enforce lifecycle transitions and **close/off** times.  
- Persist official **race results** and publish them.  
- Record **scratches** and **abandonments**; cascade to pools.

## 4) Data Model (write-side)
- `meeting` (id, venue, date, timezone)  
- `race` (id, meetingId, number, name, localStartTime, operatorStartTime, status)  
- `runner` (id, raceId, number, name, scratched, scratchReason)  
- `pool_ref` (id, raceId, product, status, openAt, closeAt)  
- `result` (raceId, placingsJson, deadHeatFlags, declaredAt, correctedOf)

## 5) Topics & Contracts

### Produced Events
- `race.opened.v1` / `race.closed.v1` / `race.abandoned.v1`  
- `pool.opened.v1` / `pool.closed.v1` / `pool.abandoned.v1`  
- `horse.scratched.v1`  
- `race.result.published.v1` / `race.result.corrected.v1`

**race.result.published.v1 (payload excerpt)**
```json
{
  "raceId":"race-456",
  "meetingId":"meet-123",
  "placings":[{"pos":1,"mask":"0x10"},{"pos":2,"mask":"0x8"},{"pos":3,"mask":"0x20"}],
  "deadHeats":[{"pos":2,"count":2}],
  "declaredAt":"2025-10-31T10:00:00Z"
}
```

### Consumed (optional)
- `calendar.sync.requested.v1` (file feeds / operator UI); responses via produced events.

## 6) Admin APIs
- `POST /api/meetings` / `GET /api/meetings/{id}`  
- `POST /api/races` / `PATCH /api/races/{id}/open|close|abandon`  
- `POST /api/races/{id}/result` (publish/correct)  
- `POST /api/races/{id}/scratch` (runnerId + reason)  
- `POST /api/pools` / `PATCH /api/pools/{id}/open|close|abandon`

## 7) Validation & Policies
- Enforce legal **open/close** windows; prevent reopen after **JUMPED/CLOSED** unless correction path.  
- Scratches before/after close follow jurisdiction policy (impacts settlement via reduction/refund later).  
- Result corrections generate `race.result.corrected.v1` and versioned `result` rows.

## 8) Persistence & Outbox
- Transactional outbox for event publication.  
- Idempotent admin commands via `clientRequestId` where applicable.

## 9) Configuration
```yaml
event:
  publish:
    topics:
      raceOpened: race.opened.v1
      raceClosed: race.closed.v1
      raceResult: race.result.published.v1
  timezoneDefault: "Asia/Singapore"
  outbox:
    maxAttempts: 10
```

## 10) Security
- Operator JWT roles for admin actions; mTLS for service-to-service; Kafka ACLs.  
- Audit trail of all lifecycle transitions with actor and reason.

## 11) Observability
- Metrics: races opened/closed on time, correction counts, scratch frequencies.  
- Tracing: correlate operator actions to downstream consumer lag.  
- Logs: structured JSON tagged with meetingId/raceId.

## 12) Testing Strategy
- Unit: lifecycle transitions, off-time enforcement, result correction.  
- Contract: event payload compatibility.  
- Integration: downstream replay with Wagering/Pool/Settlement sims.

## 13) Failure & Compensation
- If publish fails → Outbox retry/backoff; manual replay tool.  
- If invalid correction → reject with reason; maintain immutable previous result.

## 14) Open Questions
- External calendar/data feed adapters (FTP/S3/SOAP/REST).  
- Multi-operator synchronization and conflict resolution.

**References**: ADR §73, §80–§88; SYSTEM-DESIGN.md.
