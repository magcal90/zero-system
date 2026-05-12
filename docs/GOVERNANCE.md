# Documentation Governance

## Purpose
Define the executable SDD contract baseline for Zero Project documentation.

## Canonical Artifact Map

| Artifact Type | Canonical Location |
|---|---|
| Governance | `docs/GOVERNANCE.md`, `docs/TRACEABILITY.md` |
| ADRs | `docs/adr/` |
| Use cases | `docs/design/domain/usecases/` |
| API contracts | `docs/specs/openapi/` |
| Event contracts | `docs/contracts/events/` |
| Schemas | `docs/schemas/` |
| Business rules | `docs/design/domain/rules/`, `docs/rules/horse-race/` |
| Test vectors | `docs/test-vectors/` |
| Service specs | `docs/services/<service>/overview.md` |

## Single Canonical Location Rule
- Every artifact must have exactly one canonical path.
- Duplicate artifacts are not allowed in parallel locations.
- If a legacy file must remain, it must be a redirect stub to the canonical file and include `Non-canonical` in the first paragraph.
- Contract files (`event-catalog.yaml`, OpenAPI specs, ADRs, canonical schemas) are normative.
- Summary docs are descriptive and must link to normative sources.

## Safe Change Process
1. Update source rule/use-case first.
2. Update impacted API or event contracts in the same change.
3. Update schemas in the same change.
4. Update ADR if architectural behavior changes.
5. Update test vectors when rule/contract behavior changes.
6. Run `tools/verify-docs.sh` locally.
7. Merge only when verifier passes.

## Non-Canonical References
- `docs/design/data/KAFKA-TOPICS-COMBINED.md` is descriptive and non-canonical.
- `docs/architecture/topic-naming.md` is legacy/descriptive and non-canonical.
- `docs/design/shared/CONVENTIONS.md` is descriptive and non-canonical.
- `docs/design/architecture/CONTEXT-MAP.md` is descriptive and non-canonical.
- `docs/design/services/` contains supporting design notes; canonical service specs live at `docs/services/<service>/overview.md`.
- Top-level service briefs under `docs/services/*.md` are supporting references unless a page explicitly states otherwise.
- Canonical event governance is `docs/contracts/events/EVENT-GOVERNANCE.md` and `docs/contracts/events/event-catalog.yaml`.
