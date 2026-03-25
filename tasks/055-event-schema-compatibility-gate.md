# Task 055: Event Schema Compatibility Gate

## Status
Completed.

## Goal
Prevent breaking JSON event contract changes by enforcing compatibility checks pre-merge.

## Scope
1. Define compatibility policy for event schema evolution.
2. Add automated checks against event contracts/schemas.
3. Fail non-compatible changes without explicit versioning strategy.

## Acceptance
1. Backward-incompatible event changes are blocked by automated checks.
2. Compatibility policy is documented and testable.
3. Current event contracts pass the gate baseline.

## Regression Gate
- `mvn -pl tests/contract-tests -am test`
- `./scripts/run_mvp2_readiness_gate.sh --strict`

## Delivered
1. Added `scripts/check_event_contract_compatibility.py` compatibility gate with baseline-ref diff support.
2. Added `make event-contract-compat` target.
3. Enforced non-breaking policy when `schemaVersion` is unchanged:
   - field removal blocked
   - field type change blocked
   - `required` false->true blocked
4. Allows breaking changes only when `schemaVersion` increases.

## Verification
- `python3 scripts/check_event_contract_compatibility.py --base-ref HEAD~1`
- `make event-contract-compat`
- `mvn -pl tests/contract-tests -am -Dtest=IdempotencyPropagationContractTest,EventCatalogContractIntegrityTest,ServiceContractDocumentationCoverageTest test`
