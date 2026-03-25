# Task 051: OpenAPI Implementation Parity Check

## Status
Planned.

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

