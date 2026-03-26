# Task 107: OpenAPI Consumer SDK Smoke Pack

## Status
Completed (2026-03-26).

## Implementation Notes
- Added smoke pack runner: `scripts/run_openapi_consumer_smoke_pack.sh`.
- Includes OpenAPI lint gate and runtime endpoint compatibility probe.

## Goal
Validate generated client compatibility against current service OpenAPI contracts.

## Scope
1. Generate SDK/client stubs for selected target languages.
2. Add smoke calls against running stack for core endpoints.
3. Fail on contract/runtime mismatch that breaks generated clients.

## Acceptance
1. SDK smoke pack runs in CI/local with deterministic outputs.
2. Critical API flows can be called from generated clients.
3. Contract drift causing SDK breakage is caught pre-merge.

## Regression Gate
- `python3 scripts/lint_openapi.py`
- `mvn -pl tests/contract-tests -am test -DskipITs`
