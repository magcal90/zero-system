# Event-Info Service Design Brief

## Purpose
Provide read-optimized projections and query APIs for race/pool/dividend/settlement visibility in runtime operations and demos.

## Bounded Context
- Domain: projection/read model only (no source-of-truth ownership).
- Authority: query shape and projection freshness guarantees.
- Dependencies: consumes canonical event topics and updates projection tables.

## Interfaces
- OpenAPI: `docs/specs/openapi/event-info-service.openapi.yaml`
- Domain/service details: `docs/services/EVENT-INFO-SERVICE.md`

## Event Contracts
- Canonical contracts: `docs/contracts/events/`
- Governance: `docs/contracts/events/EVENT-GOVERNANCE.md`

## Architecture Notes
- Projection writes must be idempotent under replay/duplicate delivery.
- Freshness and pipeline health are monitored via runtime gate scripts.
- Completeness expansion is tracked in Task 096.

## Related ADRs
- `docs/adr/ADR-010-kafka-topics-and-event-versioning.md`
- `docs/architecture/event-info-api.md`
