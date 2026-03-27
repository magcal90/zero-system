# Pool Service Design Brief

## Purpose
Maintain pool state, accept/reject pool registrations, and produce pool lifecycle/projection events used by dividend and settlement flows.

## Bounded Context
- Domain: pool definitions, registrations, and aggregate pool metrics.
- Authority: pool registration acceptance and pool totals.
- Dependencies: consumes wagering/wallet signals and publishes pool events.

## Interfaces
- OpenAPI: `docs/specs/openapi/pool-service.openapi.yaml`
- Domain/service details: `docs/services/POOL-SERVICE.md`

## Event Contracts
- Canonical contracts: `docs/contracts/events/`
- Governance: `docs/contracts/events/EVENT-GOVERNANCE.md`

## Architecture Notes
- Uses outbox-backed event publishing with Debezium connector integration.
- Requires strict idempotency and ordering behavior for duplicate/out-of-order delivery.
- Provides inputs required by dividend declaration and settlement progression.

## Related ADRs
- `docs/adr/ADR-001-events-and-outbox.md`
- `docs/adr/ADR-010-kafka-topics-and-event-versioning.md`
