# Event Governance

## Canonical Sources
- Governance policy: `docs/contracts/events/EVENT-GOVERNANCE.md`
- Event catalog: `docs/contracts/events/event-catalog.yaml`
- Envelope schema: `docs/schemas/events/event-envelope.json`

## Topic Naming Standard
Use one topic naming scheme for all active topics:

`zero.<service>.<event>.v<schemaVersion>`

Rules:
- `service`: lowercase kebab-case service name without `-service` suffix where practical (for example `wagering`, `wallet`, `settlement`, `orchestrator`, `event-info`).
- `event`: lowercase kebab-case event semantic name.
- `schemaVersion`: integer major version.
- Unversioned active topics are not allowed.

## Envelope Requirements
Every event must include envelope metadata:
- `eventId`
- `occurredAt`
- `producer`
- `schemaName`
- `schemaVersion`

Envelope payload contract is defined in `docs/schemas/events/event-envelope.json`.

## Versioning and Compatibility
- Breaking payload change: increment major version and publish a new topic suffix `v<newMajor>`.
- Backward compatible additive change: may remain on same topic major.
- `event-catalog.yaml` must include for each contract:
  - `eventName`
  - `topic`
  - `schemaPath`
  - `schemaVersion`
  - `producer`
  - `consumers`
  - `status`
- Deprecated topics must remain listed with `status: deprecated` and replacement notes before retirement.

## Change Checklist
1. Update or add schema file under `docs/schemas/events/`.
2. Update `event-catalog.yaml` with matching topic and `schemaVersion`.
3. Ensure topic matches naming regex in verifier.
4. Update impacted use cases and service docs.
