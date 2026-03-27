# Notification Service Design Brief

## Purpose
Consume workflow/settlement/lifecycle events and dispatch notifications through configured delivery channels with auditable status tracking.

## Bounded Context
- Domain: notification scheduling, dispatch, and delivery/failure state.
- Authority: notification records and dispatch attempts.
- Dependencies: consumes cross-service events and optionally emits notification events.

## Interfaces
- OpenAPI: `docs/specs/openapi/notification-service.openapi.yaml`
- Domain/service details: `docs/services/NOTIFICATION-SERVICE.md`

## Event Contracts
- Canonical contracts: `docs/contracts/events/`
- Governance: `docs/contracts/events/EVENT-GOVERNANCE.md`

## Architecture Notes
- Runtime activation and proof automation are covered by Task 021 and `run_notification_runtime_proof.sh`.
- Uses outbox + Debezium where publish guarantees are required.
- Channel adapters should keep secrets/template material externalized.

## Related ADRs
- `docs/adr/ADR-010-kafka-topics-and-event-versioning.md`
- `docs/adr/ADR-013-security-architecture.md`
