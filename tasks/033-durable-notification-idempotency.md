# Task 033: Durable Notification Idempotency

## Status
Completed.

## Goal
Make notification deduplication durable across process restart and horizontal scaling.

## Scope
- Replace in-memory dedupe cache with persistent idempotency storage keyed by `(eventId, channel, recipient)`.
- Add deterministic duplicate outcome metrics/log markers.
- Preserve existing channel dispatch behavior for happy path.

## Delivered
1. Added durable notification idempotency contract:
   - `NotificationIdempotencyRepository` with `recordFirstTrigger(...)` and `findByKey(...)`.
2. Implemented data-access persistence for idempotency:
   - New `NOTIFICATION_IDEMPOTENCY` entity with unique key `(EVENT_ID, CHANNEL, RECIPIENT)`.
   - JPA repository + adapter with duplicate counter/last-seen updates.
3. Removed in-memory dedupe map from `KafkaNotificationListener` and switched to durable `NotificationService.recordFirstTrigger(...)`.
4. Added deterministic duplicate marker log:
   - `NOTIFY_DUPLICATE_SKIPPED eventId=... channel=... recipient=...`
5. Added restart-style dedupe coverage in messaging tests:
   - Duplicate event replay across new listener/service instance (shared durable idempotency store simulation) does not re-dispatch.

## Acceptance
- Replayed duplicate messages do not produce duplicate dispatches after restart.
- Dedupe decisions are queryable/inspectable by identifier.

## Regression Gate
- `mvn -pl notification-service -am test`
- `./scripts/verify_runtime_mvp.sh`

## Verification Snapshot (2026-03-24)
- Passed:
  - `mvn -pl notification-service/notification-domain/notification-application-service,notification-service/notification-domain/notification-domain-core,notification-service/notification-dataaccess,notification-service/notification-messaging -am test`
  - `./scripts/verify_runtime_mvp.sh` (includes INT-001 success, connector health, DLQ empty, diagnostics)
- Environment note:
  - Full `notification-application` web test (`NotificationControllerTest`) may fail in this runner due Mockito inline agent attach limitations (`AttachNotSupportedException`), unrelated to idempotency changes.
