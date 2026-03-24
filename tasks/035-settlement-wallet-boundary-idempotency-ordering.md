# Task 035: Settlement/Wallet Boundary Idempotency and Ordering

## Status
Planned.

## Goal
Strengthen settlement-to-wallet command safety under duplicate and out-of-order delivery.

## Scope
- Harden settlement wallet-command emission keys and dedupe expectations.
- Add mismatch/out-of-order rejection paths with traceable reason tags.
- Expand tests for duplicate replay and ordering edge cases.

## Acceptance
- Duplicate settlement progression cannot produce duplicate wallet side effects.
- Ordering violations are rejected/deferred with deterministic diagnostics.

## Regression Gate
- `mvn -pl settlement-service,wallet-service -am test`
- `./scripts/run_rollbet_runtime_proof.sh`
- `./scripts/run_int001_happy_path.sh`
