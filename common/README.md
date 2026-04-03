# `common/*` Modules (Transitional Guide)

This directory remains intentionally stable during Spring Boot 4 migration slices.

## Current Modules
- `common-domain`
- `common-api`
- `common-persistence-adapter`

## Taxonomy Note
The Spring Boot 4 blueprint target taxonomy is capability-oriented (`common-events`, `common-api`, `common-security`, `common-test-fixtures`). Current modules are still layer-oriented and widely consumed.

SB4-011 keeps physical modules unchanged to avoid high-churn breakage. See:
- `docs/architecture/platform/COMMON-TAXONOMY-ALIGNMENT.md`
- `common-proto` remains outside `common/*` and is tracked in the same taxonomy alignment notes.

## Guardrails
- Do not perform broad module/package moves here unless a dedicated high-churn slice explicitly approves it.
- Keep domain model concerns in `common-domain` and avoid adding unrelated runtime composition logic.
- Prefer platform starter evolution under `platform/*` for shared runtime conventions.
