# Task 061: Contract Drift Guard

## Status
Completed.

## Goal
Prevent API/event contract updates from drifting away from implementation and tests.

## Scope
1. Add CI checks requiring implementation + test touchpoints when OpenAPI/event catalog changes.
2. Emit actionable failure messages with missing files.
3. Document the policy.

## Acceptance
1. Contract-only edits fail CI unless mapped implementation/tests are present.
2. Policy is documented for contributors.
3. Existing compliant changes remain green.

## Regression Gate
- `make openapi-lint`
- `./scripts/check_event_contract_compatibility.py`
