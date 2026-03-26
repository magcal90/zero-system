# Task 086: Executable Settlement Vector Suite

## Status
Completed.

## Goal
Convert settlement regression documentation into executable test vectors.

## Scope
1. Define machine-readable vectors for WIN/PLA/FCT/PFT/TCE/TRO/QTT.
2. Add runner to execute vectors and compare expected payouts/dividends.
3. Integrate vector suite into CI/runtime checks.

## Acceptance
1. Settlement vectors execute automatically and produce pass/fail output.
2. Mismatches identify exact rule/vector deltas.
3. Vector suite is versioned and maintainable.

## Regression Gate
- `./scripts/run_settlement_regression_pack.sh`
