# Task 055: Event Schema Compatibility Gate

## Status
Planned.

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

