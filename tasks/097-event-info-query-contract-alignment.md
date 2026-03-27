# Task 097: Event-Info Query Contract Alignment

## Status
Completed on 2026-03-26 (status reconciled on 2026-03-27).

## Goal
Align event-info query APIs, OpenAPI docs, and projection fields for predictable demo consumption.

## Scope
1. Reconcile response payload shape with implemented controller outputs.
2. Align OpenAPI with real error/empty-state behavior.
3. Add contract checks for key event-info read endpoints.

## Acceptance
1. OpenAPI and runtime responses are consistent.
2. Query endpoints expose fields needed by MVP presentation scripts.
3. Contract checks fail on future drift.

## Regression Gate
- `python3 scripts/lint_openapi.py`
- `mvn -pl tests/contract-tests -am test -DskipITs`
