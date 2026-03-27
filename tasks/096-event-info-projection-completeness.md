# Task 096: Event-Info Projection Completeness

## Status
Completed on 2026-03-28.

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

## Progress Evidence (2026-03-27)
1. Added `event_info` database and role provisioning in `docker/postgres/init-multi-db.sql`.
2. Wired `event-info-service` into `docker-compose.yml` and `scripts/run_int001_happy_path.sh`.
3. Fixed event-info runtime bootstrap:
   - JPA repository discovery for `com.zero.eventinfo.dataaccess`.
   - Common messaging auto-configuration import for envelope/payload validators.
   - Disabled LDAP health indicator for local container profile assumptions so `/actuator/health` is usable for integration checks.
4. Runtime proof execution (`INT-001`) reached end-to-end success marker, but projection freshness failed:
   - `check_eventinfo_projection_freshness`: `latestRaceUpdatedAt=null`, `latestPoolSettlementUpdatedAt=null`.
   - `event_info.race_view` and `event_info.pool_view` row counts remained `0`.
5. Root cause captured from `event-info-service` logs:
   - listener attempts to deserialize Debezium-wrapped records as direct `EventEnvelope`, causing `eventId` null failures and dropping projection updates.
   - remediation tracked in `tasks/119-eventinfo-debezium-envelope-deserialization-fix.md`.
6. Post-remediation runtime evidence:
   - `INT-001` happy path passes with event-info projection updates.
   - `check_eventinfo_projection_freshness` now passes with both `latestRaceUpdatedAt` and `latestPoolSettlementUpdatedAt` populated within SLO threshold.
