# Task 064: Idempotency Key Propagation E2E

## Status
Completed.

## Goal
Enforce idempotency key propagation end-to-end across command and event boundaries.

## Scope
1. Validate mandatory idempotency headers at ingress.
2. Persist and propagate keys through outbox envelopes.
3. Verify key presence in downstream consumers.

## Acceptance
1. Missing idempotency key is rejected or defaulted per policy.
2. Key is visible in persisted outbox and consumed records.
3. Duplicate handling remains correct.

## Regression Gate
- `./scripts/run_duplicate_replay_proof.sh`
- `./scripts/run_mvp2_readiness_gate.sh --strict`
