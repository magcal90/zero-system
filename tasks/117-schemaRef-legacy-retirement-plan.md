# Task 117: schemaRef Legacy Retirement Plan

## Status
Completed on 2026-03-27.

## Goal
Define and execute a safe retirement path for legacy `schemaRef` envelope metadata where Kafka governance no longer requires it.

## Scope
1. Inventory `schemaRef` usage in envelope contracts, validators, and runtime checks.
2. Decide target end state (`deprecated optional` vs `removed`) with backward-compatibility policy.
3. Implement bounded changes in docs/validators/tests to match the chosen policy.

## Source Of Truth
1. `docs/contracts/events/event-envelope.yaml`
2. `docs/contracts/events/EVENT-GOVERNANCE.md`
3. `common/common-application/src/main/java/com/zero/common/application/schema/EnvelopeValidator.java`
4. `common/common-application/src/test/java/com/zero/common/application/schema/EnvelopeValidatorTest.java`
5. `docs/adr/ADR-021-json-kafka-event-contracts.md`

## Deliverables
- Explicit `schemaRef` policy documented in event governance.
- Validator/test behavior aligned with policy.
- Migration note for producers/consumers if behavior changes.

## Verification
- `rg -n "schemaRef" docs/contracts/events common/common-application`
- `mvn -pl common/common-application -am test -Dtest=EnvelopeValidatorTest`
- `python3 scripts/check_event_contract_compatibility.py`

## Stop Conditions
- Runtime consumers still depend on strict `schemaRef` semantics that cannot be changed safely.
- Envelope policy change requires broader contract-version bump decisions.

## Delivered
1. Documented explicit policy in event governance: `schemaRef` and `schemaVersion` are legacy, optional, and not valid as runtime contract dependencies.
2. Updated canonical envelope contract docs to mark both fields deprecated with planned major-version removal.
3. Removed runtime envelope validation dependency on `schemaRef` and added coverage proving blank legacy values no longer fail validation.
4. Hardened header projection to skip blank legacy schema headers.
