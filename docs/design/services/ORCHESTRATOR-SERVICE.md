# Orchestrator Service Design Brief

## Purpose
Coordinate multi-leg workflow progression (roll-bet orchestration), timeout recovery, and remediation actions across service boundaries.

## Bounded Context
- Domain: workflow lifecycle, leg progression, and continuation/failure transitions.
- Authority: orchestration state transitions and policy enforcement.
- Dependencies: consumes settlement/wagering signals and publishes orchestration events.

## Interfaces
- OpenAPI: `docs/specs/openapi/orchestrator-service.openapi.yaml`
- Domain/service details: `docs/services/WORKFLOW-ORCHESTRATOR-SERVICE.md`

## Event Contracts
- Canonical contracts: `docs/contracts/events/`
- Governance: `docs/contracts/events/EVENT-GOVERNANCE.md`

## Architecture Notes
- Ingress IDs are treated as opaque contract identifiers with deterministic internal mapping.
- Hardening slices cover duplicate suppression, ordering invariants, timeout action safety, and recovery proof packs.
- Readiness evidence is tracked via MVP2 runtime/readiness/signoff scripts.

## Related ADRs
- `docs/adr/ADR-004-orchestration-boundary.md`
- `docs/adr/ADR-010-kafka-topics-and-event-versioning.md`
- `docs/adr/ADR-022-orchestrator-identity-policy-lock.md`
