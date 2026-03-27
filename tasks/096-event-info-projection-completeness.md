# Task 096: Event-Info Projection Completeness

## Status
Planned (reconfirmed open on 2026-03-27).

## Goal
Raise event-info projection completeness for race/pool/result/dividend/settlement visibility in MVP demos.

## Scope
1. Verify event-info consumption coverage for active event contracts.
2. Fill projection gaps where events are consumed but not persisted/queryable.
3. Keep projection updates idempotent under replay.

## Acceptance
1. Event-info read model reflects full race lifecycle used by MVP demo.
2. Replay does not duplicate projection records.
3. Missing/invalid payloads are observable and recoverable.

## Regression Gate
- `mvn -pl event-info-service -am test`
- `./scripts/check_event_pipeline.sh --int001`
