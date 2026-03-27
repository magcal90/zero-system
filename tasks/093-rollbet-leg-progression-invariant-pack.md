# Task 093: Roll-Bet Leg Progression Invariant Pack

## Status
Completed on 2026-03-26 (status reconciled on 2026-03-27).

## Goal
Strengthen roll-bet leg-state invariants under duplicate and out-of-order delivery.

## Scope
1. Enforce monotonic leg transitions with explicit reject/defer behavior.
2. Guarantee idempotent handling for repeated leg settlement events.
3. Preserve carry-forward vs final payout boundary rules.

## Acceptance
1. Duplicate leg events cannot advance workflow twice.
2. Out-of-order events cannot skip workflow state.
3. Intermediate legs do not emit final-completion side effects.

## Regression Gate
- `./scripts/run_out_of_order_leg_proof.sh`
- `./scripts/run_duplicate_replay_proof.sh`
- `./scripts/run_rollbet_runtime_proof.sh`
