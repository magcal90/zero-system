# Task 092: Hardening Contract ID Semantics Alignment

## Status
Completed on 2026-03-26 (status reconciled on 2026-03-27).

## Goal
Align API/event contract documentation with runtime ID semantics (opaque string vs UUID constraint).

## Scope
1. Update OpenAPI and event catalog/schema metadata for ID fields.
2. Remove mismatched `format: uuid` where runtime accepts opaque IDs.
3. Keep strict UUID formats only where mandatory by design.

## Acceptance
1. Contracts no longer over-constrain ID formats relative to implementation.
2. Contract lint/check scripts pass.
3. Consumer expectations are explicitly documented.

## Regression Gate
- `python3 scripts/lint_openapi.py`
- `./scripts/check_event_contract_compatibility.py`
- `./scripts/check_event_catalog_idempotency.sh`
