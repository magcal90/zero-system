
# Notification Service — Service-Level Design

**Purpose:** Deliver user-facing notifications for a limited set of implemented event flows today, with the long-term design targeting broader ticket, refund, payout, and race-status messaging across Email, SMS, WebPush, and WebSocket/Web Publisher channels.

## Responsibilities
- Consume domain events and translate them into **user messages**.
- Manage channel routing and basic dispatch outcomes.
- Persist notification state and publish internal notification outcome events.

## Inputs (Kafka)
- `RaceOpened` (from Event Service via `zero.event.evt.v1`)
- `RaceResultPublished` (from Event Service via `zero.event.evt.v1`)
- `RaceResultCorrected` (from Event Service via `zero.event.evt.v1`)
- `RollBetContinued` (from Orchestrator via `zero.orchestrator.evt.v1`)
- `RollBetCompleted` (from Orchestrator via `zero.orchestrator.evt.v1`)
- Canonical source for active subscriptions is `docs/contracts/events/event-catalog.yaml`.
- Canonical roll-bet envelope `event_type` values are `roll-bet.continued.v1` and `roll-bet.completed.v1`.
- Temporary compatibility: legacy `roll-bet-continued` / `roll-bet-completed` are accepted during migration.
- Current implementation consumes JSON `EventEnvelope` messages directly in `KafkaNotificationListener`; it has not yet been migrated to the shared protobuf-first consumer path used by newer services.

## Outputs
- Current implementation publishes internal notification outcome events on `zero.notification.evt.v1`:
  - `notification-dispatched`
  - `notification-failed`
- Those outcome events are implementation-level JSON envelopes today and are not yet promoted as active canonical contracts in the event catalog.

## Channels
- **Email**
- **SMS**
- **Webhook**

The service-level design still mentions WebPush and WebSocket/Web Publisher, but the current implemented listener/dispatcher path only routes to Email, SMS, and Webhook recipients configured in service settings.

## Message Mapping
| Domain Event | Template | Default Channels |
|--------------|----------|------------------|
| RaceOpened | `race_opened` | Webhook |
| RaceResultPublished | `race_result_published` | Webhook |
| RaceResultCorrected | `race_result_corrected` | Webhook |
| RollBetContinued | `rollbet_continued` | Email |
| RollBetCompleted | `rollbet_completed` | Email, SMS, Webhook |

Templates are currently simple message strings assembled in the listener. Rich notification payload contracts and template catalogs remain planned work.

## Delivery Guarantees
- **At-least-once** consumption with in-memory duplicate suppression over recent `(eventId, channel, recipient)` combinations in the Kafka listener.
- Notification rows are persisted before and after dispatch so the service retains outcome state.
- The current implementation publishes outcome events directly through `KafkaTemplate`; it does not yet use the outbox path described in the broader target architecture.

## Retry Policy
- Retry/backoff matrices and provider-specific circuit breakers are part of the intended target design, but they are not fully implemented in the current code path.
- Current failure handling is immediate: the dispatcher returns success/failure and the notification is marked `DISPATCHED` or `FAILED`.

## PII & Security
- Do **not** place PII in topic keys. Encrypt sensitive payload fields at rest.
- Mask values in logs. Use KMS-backed secret rotation for provider tokens.

## Observability
- Metrics: `notif_attempts_total`, `notif_success_total`, `notif_fail_total`, `notif_latency_ms`.
- Tracing: include `eventId`, `userId`, `channel`, `provider`.
- Dashboards: SLA per channel (success rate, latency, bounce codes).

These observability targets are aspirational for now; the current implementation is primarily log-driven.

## SLOs
- P50 dispatch < 500 ms (WebSocket), < 2 s (Email/SMS).
- Success rate ≥ 99% per 15-min window (excluding user-side bounces).
