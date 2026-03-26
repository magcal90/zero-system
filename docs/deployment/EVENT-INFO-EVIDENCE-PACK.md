# Event-Info Evidence Pack

## Purpose
Provide repeatable evidence artifacts for event-info read-model visibility during MVP runs.

## Scope
This pack captures:
- event stream health snapshot
- event-info API projection output
- event-info database snapshot
- identifier linkage for traceability

## Prerequisites
- MVP runtime stack is healthy (`event-service`, `pool-service`, `wagering-service`, `dividend-service`, `settlement-service`, `event-info-service`, Kafka, Connect, Postgres).
- A scenario has already run (`INT001` or randomized scenario).

## Commands

### 1) Event pipeline snapshot
```bash
MAX_MESSAGES=10 ./scripts/check_event_pipeline.sh --int001 > /tmp/event-info-pipeline.txt
```

### 2) Event-info API snapshot
```bash
curl -fsS "http://localhost:8089/api/v1/event-info/races" > /tmp/event-info-races.json
```

Optional focused lookup:
```bash
curl -fsS "http://localhost:8089/api/v1/event-info/races/<raceId>" > /tmp/event-info-race-<raceId>.json
```

### 3) Event-info DB snapshot
```bash
docker compose exec -T postgres psql -U postgres -d event_info_service -c \
  "select race_id, phase, updated_at from race_view order by updated_at desc limit 20;" \
  > /tmp/event-info-race-view.txt
```

```bash
docker compose exec -T postgres psql -U postgres -d event_info_service -c \
  "select pool_id, pool_code, total_stake_cents, declared_dividend_cents from pool_view order by updated_at desc limit 20;" \
  > /tmp/event-info-pool-view.txt
```

## Required Traceability Fields
Capture these identifiers in your evidence bundle:
- `raceId`
- `poolId`
- `ticketId`
- `betId`
- `correlationId`

## Artifact Checklist
- `/tmp/event-info-pipeline.txt`
- `/tmp/event-info-races.json`
- `/tmp/event-info-race-view.txt`
- `/tmp/event-info-pool-view.txt`

## Notes
- Event-info IDs are UUID-typed at API boundary today.
- Upstream event payload IDs remain governed by event contracts as opaque strings unless explicitly constrained.

