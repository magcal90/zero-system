# notification-service Overview

## Responsibilities
- Own notification-service business capabilities within Zero System.
- Maintain compatibility with canonical contracts and schemas.
- Current implementation scope is intentionally narrow: race lifecycle notifications and roll-bet workflow notifications routed to configured Email, SMS, and Webhook recipients.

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

## Operational Notes
- Follow [EVENT-GOVERNANCE.md](../../contracts/events/EVENT-GOVERNANCE.md) and [GOVERNANCE.md](../../GOVERNANCE.md).
- The service doc [NOTIFICATION-SERVICE.md](../NOTIFICATION-SERVICE.md) distinguishes current implemented behavior from broader planned notification-platform capabilities.
