# Task 118: INT-001 Event-Info Runtime Proof Rerun

## Status
Completed on 2026-03-27 (proof run executed; follow-up implementation required).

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

## Execution Outcome
1. `./scripts/run_int001_happy_path.sh` passed with `[INT-001] SUCCESS` and `event-info-service` health `UP`.
2. `./scripts/check_event_pipeline.sh --int001` passed.
3. `./scripts/check_eventinfo_projection_freshness.sh` failed:
   - `latestRaceUpdatedAt=null`
   - `latestPoolSettlementUpdatedAt=null`
   - `pass=false`
4. Database evidence confirmed projection gap:
   - `event_info.race_view` row count: `0`
   - `event_info.pool_view` row count: `0`
5. Root-cause evidence from `event-info-service` logs:
   - listener deserialization failures on runtime Kafka messages (`Cannot construct instance of EventEnvelope`, `eventId` null) while consuming Debezium-wrapped records.
6. Follow-up slice created: `tasks/119-eventinfo-debezium-envelope-deserialization-fix.md`.
7. Follow-up resolved:
   - Task 119 implementation restored event-info projection flow and freshness check now passes in runtime proof.
