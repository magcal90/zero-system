# Event Service Design Brief

## Purpose
Own race and pool lifecycle commands/queries and publish canonical race/pool domain events to downstream consumers.

## Bounded Context
- Domain: race creation, opening/closing, result publication, and pool activation.
- Authority: race/pool lifecycle state transitions.
- Dependencies: publishes event/pool lifecycle events consumed by wagering, pool, and event-info.

## Interfaces
- OpenAPI: `docs/specs/openapi/event-service.openapi.yaml`
- Domain/service details: `docs/services/EVENT-SERVICE.md`

## Event Contracts
- Canonical contracts: `docs/contracts/events/`
- Governance: `docs/contracts/events/EVENT-GOVERNANCE.md`

## Architecture Notes
- Emits canonical envelope-based events via outbox + CDC.
- Serves as source for event-info projection and downstream settlement chain initiation.
- Requires strict event versioning and stable partition key semantics.

## Related ADRs
- `docs/adr/ADR-009-race-domain-and-lifecycle.md`
- `docs/adr/ADR-010-kafka-topics-and-event-versioning.md`
