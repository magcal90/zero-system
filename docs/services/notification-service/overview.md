# notification-service Overview

## Responsibilities
- Own current notification dispatch capability in the repository topology.
- Maintain compatibility with canonical contracts and schemas.
- Current implementation scope is intentionally narrow: race lifecycle notifications and roll-bet workflow notifications routed to configured Email, SMS, and Webhook recipients.
- Target architecture note: notification moves toward an
  `integration-service` module under the modularization plan.

## Local Delivery Connectors

The local Docker Compose stack runs a mock `notification-connectors` service so
Email, SMS, and Webhook dispatches return HTTP 2xx during readiness and demo
runs. This prevents false runtime errors when no real provider is configured.

For real delivery, override these environment variables before starting Compose:

```bash
export NOTIFICATION_EMAIL_ENDPOINT=https://your-email-provider.example/send
export NOTIFICATION_EMAIL_FROM=no-reply@example.com
export NOTIFICATION_EMAIL_RECIPIENT=you@example.com
export NOTIFICATION_SMS_ENDPOINT=https://your-sms-provider.example/send
export NOTIFICATION_SMS_RECIPIENT=+15551234567
export NOTIFICATION_WEBHOOK_ENDPOINT=https://your-webhook.example/notifications
```

Provider credentials should be supplied by the chosen provider integration and
must not be committed to the repository.

## APIs
- Canonical API catalog: [OpenAPI specs](../../specs/openapi/README.md)
- [NOTIFICATION-SERVICE.md](../NOTIFICATION-SERVICE.md)

## Events Produced
- See [event-catalog.yaml](../../contracts/events/event-catalog.yaml).

Current implementation detail:
- outcome events such as `notification-dispatched` and `notification-failed` are emitted on `zero.notification.evt.v1`, but they are not yet promoted as active canonical catalog contracts.

## Events Consumed
- See [event-catalog.yaml](../../contracts/events/event-catalog.yaml).

Current implementation detail:
- the Kafka listener currently handles race opened/result events plus roll-bet continued/completed events via JSON `EventEnvelope` payloads.

## Data Stores
- Refer to service implementation and [database design notes](../../design/data/database.md).

## Data Ownership
- Owns notification attempts and outcome state only.
- Must not become a business workflow orchestrator or core truth owner.

## Operational Notes
- Follow [EVENT-GOVERNANCE.md](../../contracts/events/EVENT-GOVERNANCE.md) and [GOVERNANCE.md](../../GOVERNANCE.md).
- The service doc [NOTIFICATION-SERVICE.md](../NOTIFICATION-SERVICE.md) distinguishes current implemented behavior from broader planned notification-platform capabilities.
