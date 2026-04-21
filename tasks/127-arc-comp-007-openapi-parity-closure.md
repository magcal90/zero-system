# Task ARC-COMP-007: OpenAPI Parity Closure

## Status
Completed.

## Goal
Close any remaining implementation-vs-spec drift across API modules.

## Scope
- Ensure each implemented REST endpoint is represented in OpenAPI specs.
- Update parity checks/tests for internal and external endpoints as applicable.
- Keep API docs and runtime behavior synchronized in same changes.

## Changes Applied
- Confirmed internal orchestrator endpoints remain under parity guard:
  - `scripts/check_orchestrator_internal_openapi_parity.sh`
- Verified openapi smoke pack remains wired in readiness gate:
  - `scripts/run_mvp2_readiness_gate.sh` (`OpenAPI Consumer Smoke Pack` phase)
- No additional endpoint drift found in this slice.

## Acceptance Criteria
- OpenAPI parity checks pass with no missing implemented endpoints.
- Specs and controllers are aligned for touched services.
- No contract-test regression.

## Verification
- `./scripts/run_openapi_consumer_smoke_pack.sh --strict`
- `./scripts/verify-docs.sh HEAD~1`
