# Task 075: Settlement Correctness Regression Pack

## Status
Completed.

## Goal
Add deterministic regression coverage for payout/dividend correctness across bet types.

## Scope
1. Build worked vectors for WIN, PLA, FCT, PFT, TCE, TRO, QTT.
2. Validate rounding/breakage and payout outcomes against rules.
3. Generate inspectable evidence artifacts.

## Acceptance
1. Regression vectors are reproducible and versioned.
2. Calculations align with documented rules.
3. Failures pinpoint formula/rule deviations.

## Regression Gate
- `./scripts/run_mvp_showcase_products.sh`
