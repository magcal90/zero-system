# ADR-022: Orchestrator Identity Policy Lock

**Status:** Proposed
**Date:** 2026-03-26

## Context
Roll-bet orchestration consumes events from multiple producers where identifier fields are externally opaque. Historical UUID-only parsing caused progression drops when upstream IDs were valid but non-UUID-form. The orchestrator still requires strict internal workflow identity semantics for persistence and deduplication.

## Decision
Adopt a locked identity policy for orchestrator boundaries:

1. Tolerant ingress:
- External payload IDs for `workflowId`, `rollBetId`, and `betId` are treated as opaque strings at ingress.
- Ingress must not reject solely due to non-UUID textual form when contract marks the field as opaque.

2. Strict internal identity:
- Orchestrator keeps strict internal workflow identity for persistence/uniqueness.
- Mapping from external opaque IDs to internal keys must be deterministic and stable.

3. Contract alignment:
- Event contracts and governance docs must explicitly distinguish opaque ingress IDs vs internal strict IDs.
- Drift checks must fail when docs and implementation reintroduce UUID-only assumptions for opaque ingress fields.

## Consequences
- Mixed UUID/ULID upstream traffic can progress through orchestration reliably.
- Internal deduplication/timeout logic remains deterministic.
- Additional governance checks are required to keep policy from drifting.

## Alternatives Considered
1. Keep UUID-only ingress parsing:
- Rejected due to avoidable event drops and migration friction.

2. Make internal workflow identity fully string-based:
- Rejected for now due to larger persistence and query impact beyond this slice.

## Related ADRs
- ADR-008: Correlation and Tracking Identifiers
- ADR-010: Message Delivery Guarantees, Idempotency, and Topic Conventions
- ADR-021: JSON Kafka Event Contracts

