# Event Contracts

## Purpose
This folder defines the contract catalog for integration events used between services.
Canonical policy is defined in [EVENT-GOVERNANCE.md](EVENT-GOVERNANCE.md).

## Contract Model
Each event contract entry should include:
- topic name
- semantic version
- producer service
- consumer services
- payload schema path (`docs/schemas/events/*.json`)
- compatibility mode and ownership

## Current Files
- `event-catalog.yaml` - canonical event contract index.
- `EVENT-GOVERNANCE.md` - naming, envelope, and versioning rules.

## Change Rules
- Any new Kafka topic or payload change must update this catalog.
- Major breaking changes require a new topic version suffix (`.v2`, `.v3`, ...).
- Keep envelope metadata aligned with `docs/schemas/events/event-envelope.json`.
- Keep delivery and naming aligned with ADR-010.
