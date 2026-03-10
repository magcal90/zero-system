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
- payload protobuf path (`common-proto/src/main/proto/com/zero/events/**/*.proto`)
- payload protobuf message (`com.zero.events.<domain>.v1.<MessageName>`)
- compatibility mode and ownership

Notes:
- `eventName` in `event-catalog.yaml` is a catalog identifier slug.
- Envelope `event_type` naming is governed by `EVENT-GOVERNANCE.md` (`<domain>.<action>.v<schemaVersion>`).

## Current Files
- `event-catalog.yaml` - canonical event contract index.
- `EVENT-GOVERNANCE.md` - naming, envelope, and versioning rules.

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
- Keep envelope metadata aligned with `common-proto/src/main/proto/com/zero/events/common/v1/EventEnvelope.proto`.
- Keep delivery and naming aligned with ADR-010.
