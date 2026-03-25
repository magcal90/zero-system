# Task 070: Ordering Guarantees Audit

## Status
Completed.

## Goal
Verify and enforce ordering guarantees per aggregate.

## Scope
1. Audit partition-key strategy across emitted events.
2. Add tests for ordering-sensitive workflows.
3. Fail fast on ordering regressions.

## Acceptance
1. Aggregate ordering strategy is documented and validated.
2. Ordering regression tests exist for critical flows.
3. Out-of-order handling remains deterministic.

## Regression Gate
- `./scripts/run_out_of_order_leg_proof.sh`
