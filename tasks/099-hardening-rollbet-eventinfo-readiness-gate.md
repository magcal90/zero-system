# Task 099: Hardening + Roll-Bet + Event-Info Readiness Gate

## Status
Completed on 2026-03-26 (status reconciled on 2026-03-27).

## Goal
Close this slice pack with one deterministic readiness gate covering hardening, roll-bet resilience, and event-info visibility.

## Scope
1. Execute prioritized runtime proofs in one pass.
2. Capture pass/fail evidence and unresolved risks.
3. Update readiness summary for MVP demo go/no-go.

## Readiness Notes
- `docs/deployment/MVP2-READINESS-099.md`

## Acceptance
1. INT001, roll-bet runtime, roll-bet recovery, and randomized MVP scenario pass.
2. Event pipeline and OpenAPI checks pass.
3. Readiness summary clearly states residual non-blockers vs blockers.

## Regression Gate
- `./scripts/run_int001_happy_path.sh`
- `./scripts/run_rollbet_runtime_proof.sh`
- `./scripts/run_rollbet_recovery_proof.sh`
- `./scripts/run_mvp_randomized_scenario.sh --seed 20260326 --bets-per-pool 100 --runner-count 12 --skip-build`
- `./scripts/check_event_pipeline.sh --int001`
- `python3 scripts/lint_openapi.py`
