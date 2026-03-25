# Task 058: Runtime Chaos Pack (Bounded)

## Status
Completed.

## Goal
Add bounded runtime fault drills and prove deterministic recovery without business data loss.

## Scope
1. Introduce bounded fault scenarios (connector restart, consumer pause, transient service outage).
2. Capture recovery evidence artifacts for each scenario.
3. Keep drills deterministic and safe for local MVP proof environments.

## Acceptance
1. Each drill has clear expected behavior and pass/fail criteria.
2. Recovery evidence confirms processing resumes and state converges.
3. Existing runtime proof scripts remain green outside fault windows.

## Regression Gate
- `./scripts/run_mvp2_readiness_gate.sh --strict`
- chaos drill scripts introduced in this slice

## Delivered
1. Added `scripts/run_runtime_chaos_pack.sh` to execute a bounded chaos pack with deterministic pass/fail checks.
2. Implemented connector restart drill (`settlement-outbox-connector`) with task-state convergence checks.
3. Implemented consumer pause/resume drill by stopping `notification-service`, publishing `betting.settlement.completed.v1`, restarting the service, and proving eventual notification persistence.
4. Integrated transient service outage drill by invoking `./scripts/run_rollbet_recovery_proof.sh` and recording outcome.
5. Added consolidated artifact output at `/tmp/runtime-chaos-pack-summary.json` with per-drill evidence paths.

## Verification
1. `./scripts/run_runtime_chaos_pack.sh` ✅
2. Summary: `/tmp/runtime-chaos-pack-summary.json` (`overallStatus=PASS`, all 3 drills `PASS`)
