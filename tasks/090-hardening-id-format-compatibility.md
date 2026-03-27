# Task 090: Hardening ID Format Compatibility (UUID + ULID)

## Status
Completed on 2026-03-26 (status reconciled on 2026-03-27).

## Goal
Allow core ingestion paths to accept both UUID and ULID-style identifiers without breaking existing UUID flows.

## Scope
1. Inventory strict UUID parsing across runtime listeners/controllers.
2. Introduce tolerant parsing/validation where IDs are logically opaque.
3. Keep domain invariants explicit where true UUID semantics are required.

## Acceptance
1. Existing UUID traffic remains unchanged.
2. ULID-form IDs do not fail purely due to format in tolerant paths.
3. Rejected IDs return deterministic validation reasons.

## Regression Gate
- `mvn -pl wagering-service,orchestrator-service,notification-service,event-info-service -am test`
- `./scripts/run_int001_happy_path.sh`
