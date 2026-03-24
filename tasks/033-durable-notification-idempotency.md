# Task 033: Durable Notification Idempotency

## Status
Planned.

## Goal
Make notification deduplication durable across process restart and horizontal scaling.

## Scope
- Replace in-memory dedupe cache with persistent idempotency storage keyed by `(eventId, channel, recipient)`.
- Add deterministic duplicate outcome metrics/log markers.
- Preserve existing channel dispatch behavior for happy path.

## Acceptance
- Replayed duplicate messages do not produce duplicate dispatches after restart.
- Dedupe decisions are queryable/inspectable by identifier.

## Regression Gate
- `mvn -pl notification-service -am test`
- `./scripts/verify_runtime_mvp.sh`
