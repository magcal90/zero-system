# Task 087: Partition-Key Build-Time Validator

## Status
Completed.

## Goal
Enforce partition-key consistency for ordering-sensitive events at build time.

## Scope
1. Define keying policy for core aggregates.
2. Add static/runtime validation to detect keying violations.
3. Fail build/checks when policy violations occur.

## Acceptance
1. Keying policy is explicit and enforced.
2. Violations are caught before runtime.
3. Ordering-sensitive paths remain consistent.

## Regression Gate
- `./scripts/check_ordering_guarantees.sh`
