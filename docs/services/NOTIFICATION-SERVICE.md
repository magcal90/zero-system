
# Notification Service — Service-Level Design

**Purpose:** Deliver user-facing notifications for ticket updates, refunds, payouts, race status, and operational advisories via Email, SMS, WebPush, WebSocket (via the Web Publisher).

## Responsibilities
- Consume domain events and translate them into **user messages**.
- Manage channel routing, templates, and retries.
- Provide delivery receipts to Event Info / Audit streams.

## Inputs (Kafka)
- `RaceOpened` (from Event Service via `zero.event.evt.v1`)
- `RaceResultPublished` (from Event Service via `zero.event.evt.v1`)
- `RaceResultCorrected` (from Event Service via `zero.event.evt.v1`)
- `RollBetContinued` (from Orchestrator via `zero.orchestrator.evt.v1`)
- `RollBetCompleted` (from Orchestrator via `zero.orchestrator.evt.v1`)
- Canonical source for active subscriptions is `docs/contracts/events/event-catalog.yaml`.
- Canonical roll-bet envelope `event_type` values are `roll-bet.continued.v1` and `roll-bet.completed.v1`.
- Temporary compatibility: legacy `roll-bet-continued` / `roll-bet-completed` are accepted during migration.

## Outputs
- No active outbound Kafka integration contract is currently cataloged for Notification Service.
- Delivery receipts are internal/planned until corresponding protobuf + catalog entries are added.

## Channels
- **Email** (SMTP/API)
- **SMS** (Telco API)
- **WebPush** (push subscription)
- **WebSocket** (via Web Publisher service topic → in-memory fanout)

## Message Mapping
| Domain Event | Template | Default Channels |
|--------------|----------|------------------|
| RaceOpened | `race_opened` | Webhook |
| RaceResultPublished | `race_result_published` | Webhook |
| RaceResultCorrected | `race_result_corrected` | Webhook |
| RollBetContinued | `rollbet_continued` | Email |
| RollBetCompleted | `rollbet_completed` | Email, SMS, Webhook |

Templates are parameterized. See `common-proto/src/main/proto/com/zero/events/notification/v1/*.proto` and `templates/*.md`.

## Delivery Guarantees
- **At-least-once** consumption with **idempotent dispatch** using `(userId, eventId, channel)` as the idempotency key.  
- Provider adapters implement **dedupe** (e.g., SMTP Message-ID, SMS reference).  
- Outbox pattern for Notification → Kafka receipts.

## Retry Policy
- **Per channel backoff matrix:**  
  - Email: 5 attempts (10s, 30s, 2m, 10m, 30m)  
  - SMS: 4 attempts (10s, 1m, 5m, 15m)  
  - WebPush/WebSocket: 6 attempts (1s, 2s, 4s, 8s, 16s, 32s)
- After max attempts → route to DLQ `notification.dlq` and surface failure in internal ops telemetry.
- Circuit breaker per provider (open for 2 minutes on repeated 50x).

## PII & Security
- Do **not** place PII in topic keys. Encrypt sensitive payload fields at rest.
- Mask values in logs. Use KMS-backed secret rotation for provider tokens.

## Observability
- Metrics: `notif_attempts_total`, `notif_success_total`, `notif_fail_total`, `notif_latency_ms`.
- Tracing: include `eventId`, `userId`, `channel`, `provider`.
- Dashboards: SLA per channel (success rate, latency, bounce codes).

## SLOs
- P50 dispatch < 500 ms (WebSocket), < 2 s (Email/SMS).
- Success rate ≥ 99% per 15-min window (excluding user-side bounces).
