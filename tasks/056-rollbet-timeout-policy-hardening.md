# Task 056: Roll-Bet Timeout Policy Hardening

## Status
Planned.

## Goal
Define and enforce deterministic timeout/retry behavior for roll-bet workflow progression.

## Scope
1. Specify timeout thresholds and retry/backoff policy.
2. Implement bounded timeout handling in orchestrator workflow transitions.
3. Emit observable timeout/recovery events and logs.

## Acceptance
1. Timed-out roll-bet workflow states are detectable and actionable.
2. Retry behavior is bounded and deterministic.
3. Normal roll-bet progression remains unaffected.

## Regression Gate
- `./scripts/run_rollbet_runtime_proof.sh`
- `./scripts/run_rollbet_recovery_proof.sh`

