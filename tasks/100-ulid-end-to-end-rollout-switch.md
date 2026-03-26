# Task 100: ULID End-to-End Rollout Switch

## Status
Completed (2026-03-26).

## Implementation Notes
- Wagering ID generation strategy supports UUID/ULID via `wagering.id.generation-strategy`.
- Mixed-format ingress compatibility remains in orchestrator/notification listeners.
- Rollback remains one config change (`uuid`).

## Goal
Switch new ID generation from UUID to ULID where IDs are opaque, after compatibility hardening is in place.

## Scope
1. Add configurable ID-generation strategy (UUID/ULID) in wagering and related emitters.
2. Keep backward-compatible ingestion for both formats.
3. Add rollback toggle and rollout guidance.

## Acceptance
1. New IDs can be generated in ULID mode without runtime regressions.
2. Existing UUID-based traffic continues to work.
3. Rollback to UUID generation is one config change.

## Regression Gate
- `mvn -pl wagering-service,orchestrator-service,notification-service -am test -DskipITs`
- `./scripts/run_int001_happy_path.sh`
- `./scripts/run_mvp_randomized_scenario.sh --seed 20260326 --bets-per-pool 100 --runner-count 12 --skip-build`
