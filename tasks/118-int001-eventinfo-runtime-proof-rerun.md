# Task 118: INT-001 Event-Info Runtime Proof Rerun

## Status
Planned.

## Goal
Produce fresh end-to-end proof that INT-001 passes after event-info runtime health and wiring fixes.

## Scope
1. Run full `INT-001` happy-path flow on clean compose state.
2. Capture key proof points for event-info health, projection freshness checks, and final success markers.
3. Record failures (if any) as concrete follow-up slices rather than doc-only status changes.

## Source Of Truth
1. `scripts/run_int001_happy_path.sh`
2. `scripts/check_eventinfo_projection_freshness.sh`
3. `scripts/check_event_pipeline.sh`
4. `tasks/096-event-info-projection-completeness.md`

## Deliverables
- Evidence that `INT-001` completes with event-info service healthy.
- Projection freshness result and pipeline check output summary.
- Updated status/evidence in Task 096 only if runtime proof is successful.

## Verification
- `./scripts/run_int001_happy_path.sh`
- `./scripts/check_eventinfo_projection_freshness.sh`
- `./scripts/check_event_pipeline.sh --int001`

## Stop Conditions
- INT-001 fails due to unrelated pre-existing platform instability.
- Event-info projection remains incomplete and needs additional implementation slices.
