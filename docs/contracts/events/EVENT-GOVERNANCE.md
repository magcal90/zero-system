# Event Governance

## Canonical Sources
- Governance policy: `docs/contracts/events/EVENT-GOVERNANCE.md`
- Event catalog: `docs/contracts/events/event-catalog.yaml`
- Canonical payload and envelope field definitions: `docs/contracts/events/*.yaml`

Compatibility note:
- `common-proto` references are legacy traceability artifacts for the current migration and are not the canonical Kafka contract source.

## Topic Naming Standard
Use one topic naming scheme for all active topics:

`zero.<service>.<type>.v<schemaVersion>`

Rules:
- `service`: lowercase service token aligned with ADR-010 (for example `wagering`, `wallet`, `settlement`, `event`, `eventinfo`, `dividend`, `orchestrator`).
- `type`: one of `cmd`, `evt`, `pub`.
- `schemaVersion`: integer major version.
- Unversioned active topics are not allowed.

## Envelope Requirements
Every event must include envelope metadata:
- `event_id`
- `event_type`
- `event_version`
- `occurred_at`
- `correlation_id`
- `source`

Envelope payload contract is defined by this governance file plus the event catalog and per-event YAML contract files under `docs/contracts/events/`.

### Legacy Envelope Fields
- `schemaRef` and `schemaVersion` are legacy compatibility metadata only.
- Producers should omit these fields for new/updated Kafka publishers.
- Consumers must not require these fields for validation, routing, or processing decisions.
- Retirement target: remove both fields from canonical envelope in the next breaking envelope major version.

### Identifier Semantics
- By default, domain identifiers in payloads/envelope are **opaque strings**.
- Producers and consumers must not assume a specific textual format unless the contract explicitly requires one.
- UUID and ULID-shaped values are both acceptable for opaque IDs.
- Strict UUID requirement must be declared explicitly at the owning API/service boundary and reflected in that boundary's OpenAPI contract.

### Event Type Naming (Envelope `event_type`)
Canonical style for `event_type` is:

`<domain>.<action>.v<schemaVersion>`

Rules:
- Lowercase dot-delimited segments.
- Hyphen is allowed inside a segment where domain vocabulary requires it (for example `roll-bet`).
- Must end with `.v<major>` (for example `race.opened.v1`, `roll-bet.completed.v1`).

Legacy non-versioned event types are compatibility-only and must be explicitly documented at consumer boundaries until removed.

`event-catalog.yaml` is the canonical list of active cross-service event contracts.
`common-proto` may contain compatibility definitions for legacy tooling or approved gRPC APIs, but it is not the canonical Kafka contract source.

## Versioning and Compatibility
- Breaking payload change: increment major version and publish a new topic suffix `v<newMajor>`.
- Backward compatible additive change: may remain on same topic major.
- `event-catalog.yaml` must include for each contract:
  - `eventName`
  - `contractFile`
  - `topic`
  - `schemaVersion`
  - `producer`
  - `consumers`
  - `status`
- Deprecated topics must remain listed with `status: deprecated` and replacement notes before retirement.

## Identifier Field Semantics
- Event identifier fields such as `betId`, `ticketId`, `workflowId`, and `rollBetId` are treated as opaque strings unless a contract explicitly states UUID-only semantics.
- Producers may emit UUID or ULID-form strings for these fields.
- Consumers must not reject solely because the identifier is not UUID-form when UUID is not explicitly required by the contract.

### Orchestrator Identity Policy Lock
- Orchestrator ingress treats `workflowId`, `rollBetId`, and `betId` as opaque contract identifiers.
- Orchestrator may map opaque ingress IDs to strict internal keys for persistence, deduplication, and timeout handling.
- Mapping must be deterministic for the same input identifier and stable across retries/replays.
- Contract docs must not imply UUID-only ingress for these fields unless explicitly required by contract version.
- Policy authority: `docs/adr/ADR-022-orchestrator-identity-policy-lock.md`.

## Change Checklist
1. Update or add the Kafka contract entry under `docs/contracts/events/`.
2. Update `event-catalog.yaml` with matching topic and `schemaVersion`.
3. Ensure topic matches naming regex in verifier.
4. Update impacted use cases and service docs.
