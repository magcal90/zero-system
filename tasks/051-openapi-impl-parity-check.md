# Task 051: OpenAPI Implementation Parity Check

## Status
Completed.

## Goal
Add automated checks to detect drift between REST controller surfaces and documented OpenAPI operations.

## Scope
1. Validate path/method parity between implementation and OpenAPI specs.
2. Detect missing or undocumented endpoints.
3. Detect obvious response/status-code drift where feasible.

## Acceptance
1. Parity check fails on implementation/spec mismatch.
2. Existing REST services are covered by parity checks.
3. Drift is reported with actionable service/endpoint references.

## Regression Gate
- `mvn -pl tests/contract-tests -am test`
- targeted module tests for changed REST services

## Delivered
1. Added `OpenApiImplementationParityTest` in contract tests.
2. Implemented static controller mapping extraction and OpenAPI path/method comparison per REST service module.
3. Fails with module-scoped endpoint details when implementation is undocumented.

## Verification
- `mvn -pl tests/contract-tests -am -Dtest=OpenApiImplementationParityTest,ServiceContractDocumentationCoverageTest test`
