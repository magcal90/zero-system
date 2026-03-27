# Task 111: ID Compatibility Guard for OpenAPI Parameters

## Status
Completed on 2026-03-27.

## Goal
Close the ID-compatibility governance blind spot by detecting UUID constraints on opaque ID fields in OpenAPI parameter definitions.

## Scope
1. Update `scripts/check_id_compat_window.sh` to validate both schema-property style and parameter style (`name: <id>` with nearby `format: uuid`).
2. Cover path/query/header parameter cases for opaque IDs (`requestId`, `correlationId`, `ticketId`, `betId`, `workflowId`, `rollBetId`).
3. Add/adjust tests or fixture checks to prevent regressions.

## Source Of Truth
1. `scripts/check_id_compat_window.sh`
2. `docs/deployment/ID-COMPATIBILITY-WINDOW-101.md`
3. `docs/specs/openapi/*.openapi.yaml`

## Deliverables
- Enhanced ID compatibility checker with parameter-level detection.
- Failing behavior for newly detected UUID-constrained opaque IDs in strict mode.
- Updated task notes for affected ID-hardening slices if needed.

## Verification
- `./scripts/check_id_compat_window.sh --strict`
- `python3 scripts/lint_openapi.py`

## Stop Conditions
- Checker creates false positives for intentionally UUID-only boundaries.
- No deterministic rule can distinguish opaque vs strict UUID fields.
