
# Notification Service — Service-Level Design

**Purpose:** Deliver user-facing notifications for ticket updates, refunds, payouts, race status, and operational advisories via Email, SMS, WebPush, WebSocket (via the Web Publisher).

## Responsibilities
- Consume domain events and translate them into **user messages**.
- Manage channel routing, templates, and retries.
- Provide delivery receipts to Event Info / Audit streams.

## Inputs (Kafka)
- `TicketUpdated` (from Wagering) — ticket status changes (REJECTED, ACCEPTED, SETTLED, PAID)
- `WalletRefundCompleted` (from Wallet) — refund confirmation
- `DividendDeclared`, `RaceResultPublished` (from Settlement) — optional broadcast

## Outputs
- `NotificationDispatched` — success receipt per user+channel
- `NotificationFailed` — failure with reason and retry state

## Channels
- **Email** (SMTP/API)
- **SMS** (Telco API)
- **WebPush** (push subscription)
- **WebSocket** (via Web Publisher service topic → in-memory fanout)

## Message Mapping
| Domain Event | Template | Default Channels |
|--------------|----------|------------------|
| TicketUpdated(REJECTED) | `ticket_rejected` | Email, WebSocket |
| WalletRefundCompleted | `refund_completed` | Email, WebSocket |
| TicketUpdated(SETTLED) | `ticket_settled` | WebSocket, WebPush (opt-in) |
| DividendDeclared | `dividend_declared` | WebSocket (public), Email (opt-in) |

Templates are parameterized. See `schemas/notification.proto` and `templates/*.md`.

## Delivery Guarantees
- **At-least-once** consumption with **idempotent dispatch** using `(userId, eventId, channel)` as the idempotency key.  
- Provider adapters implement **dedupe** (e.g., SMTP Message-ID, SMS reference).  
- Outbox pattern for Notification → Kafka receipts.

## Retry Policy
- **Per channel backoff matrix:**  
  - Email: 5 attempts (10s, 30s, 2m, 10m, 30m)  
  - SMS: 4 attempts (10s, 1m, 5m, 15m)  
  - WebPush/WebSocket: 6 attempts (1s, 2s, 4s, 8s, 16s, 32s)
- After max attempts → `NotificationFailed` + DLQ `notification.dlq`.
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
