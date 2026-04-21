# Event Contracts

## Purpose
This folder defines the contract catalog for integration events used between services.
Canonical policy is defined in:
- [EVENT-GOVERNANCE.md](EVENT-GOVERNANCE.md)
- [COMPATIBILITY-POLICY.md](COMPATIBILITY-POLICY.md)

## Contract Model
Each event contract entry should include:
- contract file path
- topic name
- semantic version
- producer service
- consumer services
- envelope fields and payload field definitions in YAML
- compatibility mode and ownership

Notes:
- `eventName` in `event-catalog.yaml` is a catalog identifier slug.
- Envelope `event_type` naming is governed by `EVENT-GOVERNANCE.md` (`<domain>.<action>.v<schemaVersion>`).
- `common-proto` references are compatibility-only for the current migration and are not the canonical Kafka contract source.

## Current Files
- `event-catalog.yaml` - canonical event contract index.
- `event-envelope.yaml` - canonical shared Kafka envelope contract.
- `EVENT-GOVERNANCE.md` - naming, envelope, and versioning rules.
- `COMPATIBILITY-POLICY.md` - backward-compatibility rules and CI enforcement.
- `../../architecture/event-topology.yaml` - descriptive topology input.
- `../../architecture/kafka-topology.puml` - generated topology output.

## Topology Generation
- Canonical source: `event-catalog.yaml`
- Descriptive fallback: `docs/architecture/event-topology.yaml`
- Generated output: `docs/architecture/kafka-topology.puml`
- Generator: `python3 scripts/generate_event_topology.py`

The generated PlantUML diagram is a derived artifact for visualization and must not override the canonical contract catalog.

## RECT-001 Correction Foundation
- `RECT-001` established governance alignment and no-op runtime mode while correction contracts were still planned.

## GOV-003 Activation Prerequisites
Rectification runtime activation is gated by the full `rectification-v1` contract set:
- `race-result-corrected`
- `bet-adjustment-computed`
- `receivable-created`
- `receivable-reduced`
- `receivable-settled`

Activation guardrails:
- No partial activation of `rectification-v1` contracts.
- `COMPENSATING_DELTA_OPTION_B` requires full set activation.

## RECT-002 Bounded Activation
- `rectification-v1` contracts are now active.
- Runtime behavior in this slice is bounded to:
  - correction event recognition
  - replay-safe/idempotent gated handling
- Full adjustment emission and receivable lifecycle execution remain for later runtime slices.

## Change Rules
- Any new Kafka topic or payload change must update this catalog.
- Major breaking changes require a new topic version suffix (`.v2`, `.v3`, ...).
- Keep envelope metadata aligned with `EVENT-GOVERNANCE.md`.
- Keep delivery and naming aligned with ADR-010.
- Regenerate `docs/architecture/kafka-topology.puml` when producer or consumer mappings change.
