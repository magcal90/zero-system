# ADR-021: JSON Kafka Event Contracts

**Status:** Accepted
**Date:** 2026-03-13

## Context
The active Zero event pipeline now uses the CDC Debezium outbox standard from [ADR-018](ADR-018-cdc-outbox-standard.md). In that runtime path:

- services persist domain events into `outbox_event`
- Debezium publishes those events to Kafka
- the Kafka wire payload is JSON

The repository still contains a mixed contract model:

- Kafka runtime transport is JSON
- many docs still describe `common-proto` as the canonical Kafka contract source
- protobuf-generated types remain in code, tests, and the bounded wagering gRPC surface

That mixed model increases migration risk and caused real runtime failures when consumers still assumed protobuf bytes on Kafka topics after producers had switched to Debezium JSON.

## Decision
For Kafka integration events, standardize on **JSON contracts**.

- **Canonical Kafka contract**
  - The canonical contract for Kafka events is the governed JSON event envelope plus JSON payload field definitions documented under `docs/contracts/events/`.
  - `docs/contracts/events/event-catalog.yaml` is the authoritative catalog of active Kafka contracts.
  - `docs/contracts/events/EVENT-GOVERNANCE.md` defines the envelope fields, naming, versioning, and lifecycle rules.

- **Transport rule**
  - Kafka integration events use the JSON envelope emitted by the CDC Debezium outbox path.
  - Consumers must not assume protobuf wire payloads on Kafka topics governed by the outbox standard.

- **Protobuf scope**
  - Protobuf is no longer the canonical contract source for Kafka events.
  - Protobuf remains allowed only for approved synchronous gRPC APIs, per [ADR-007](ADR-007-gRPC-Service-Contracts.md).
  - Existing `common-proto` event definitions are transitional compatibility artifacts until the remaining code, tests, and docs are migrated.

- **Contract documentation rule**
  - New Kafka events must be defined in `docs/contracts/events/` first.
  - Event catalog entries may retain legacy proto references temporarily for traceability during migration, but those references are no longer normative for Kafka.

## Consequences
- Kafka contract governance aligns with the actual Debezium runtime.
- Docs, tests, and consumer implementations can converge on one transport model.
- `common-proto` becomes a smaller surface focused on justified gRPC contracts rather than carrying the entire Kafka contract model.
- The repository needs a staged migration to remove protobuf-first assumptions from:
  - contract docs
  - service docs
  - tests and fixtures
  - producer/consumer helpers that still treat protobuf as normative for Kafka

## Migration Notes
- Keep existing proto references only as compatibility metadata while the repo transitions.
- Do not introduce new protobuf-first Kafka contracts.
- Update event validation and topology tooling to treat JSON contract docs as canonical.
- Remove or archive obsolete `common-proto` event definitions once the last Kafka dependency is gone.

## Related ADRs
- ADR-007: gRPC Service Contracts for Internal Calls
- ADR-010: Message Delivery Guarantees, Idempotency, and Topic Conventions
- ADR-018: CDC Outbox Standard
