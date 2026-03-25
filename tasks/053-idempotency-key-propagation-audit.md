# Task 053: Idempotency-Key Propagation Audit

## Status
Completed.

## Goal
Ensure correlation/idempotency identifiers are propagated and traceable across command and event boundaries end-to-end.

## Scope
1. Audit active command/event paths for missing or transformed identifiers.
2. Add enforcement checks where propagation can break.
3. Extend proofs/tests to assert propagation correctness.

## Acceptance
1. Each business flow is traceable by a stable correlation/idempotency identifier.
2. Missing-key scenarios are rejected or corrected deterministically.
3. Evidence scripts surface identifier lineage clearly.

## Regression Gate
- `./scripts/run_mvp2_readiness_gate.sh --strict`
- targeted messaging/service tests for identifier handling

## Delivered
1. Added `IdempotencyPropagationContractTest` to enforce:
   - `correlationId` remains required in canonical event envelope contract.
   - all `status: active` event contracts define non-empty `idempotency.key`.
2. Added missing idempotency keys for active rectification contracts:
   - `race-result-corrected.yaml`
   - `receivable-reduced.yaml`
   - `receivable-settled.yaml`

## Verification
- `mvn -pl tests/contract-tests -am -Dtest=IdempotencyPropagationContractTest,OpenApiImplementationParityTest,ServiceContractDocumentationCoverageTest test`
