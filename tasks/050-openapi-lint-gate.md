# Task 050: OpenAPI Lint Gate

## Status
Completed.

## Goal
Add deterministic OpenAPI lint/validation execution for all specs under `docs/specs/openapi/` and fail fast in CI on invalid API contracts.

## Scope
1. Add or wire a repository script/target to lint all OpenAPI files.
2. Integrate lint execution into CI.
3. Keep generated aggregate spec handling deterministic.

## Acceptance
1. Invalid OpenAPI spec changes fail local gate and CI.
2. All current OpenAPI specs pass lint/validation.
3. No impact to runtime behavior.

## Regression Gate
- `mvn -pl tests/contract-tests -am test`
- OpenAPI lint script/target over `docs/specs/openapi/*.yaml`

## Delivered
1. Added `scripts/lint_openapi.py` for deterministic repository OpenAPI checks.
2. Added `make openapi-lint` target.
3. Wired docs CI to run `make openapi-lint`.

## Verification
- `make openapi-lint`
- `mvn -pl tests/contract-tests -am -Dtest=ServiceContractDocumentationCoverageTest test`
