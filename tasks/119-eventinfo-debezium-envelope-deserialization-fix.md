# Task 119: Event-Info Debezium Envelope Deserialization Fix

## Status
Completed on 2026-03-28.

## Goal
Make `event-info-service` consume Debezium outbox topic records correctly so projection tables are populated in INT-001 and freshness checks pass.

## Scope
1. Update `KafkaEventInfoListener` to parse Debezium `{"schema":...,"payload":...}` records and extract the inner event envelope safely.
2. Keep compatibility with direct raw envelope payloads used by targeted unit tests or dev tooling where needed.
3. Add/adjust tests covering both Debezium-wrapped and raw envelope message shapes.

## Source Of Truth
1. `event-info-service/event-info-messaging-adapter/src/main/java/com/zero/eventinfo/messaging/KafkaEventInfoListener.java`
2. `event-info-service/event-info-messaging-adapter/src/test/java/com/zero/eventinfo/messaging/KafkaEventInfoListenerTest.java`
3. `scripts/run_int001_happy_path.sh`
4. `scripts/check_eventinfo_projection_freshness.sh`

## Deliverables
- Robust deserialization path for Debezium outbox records.
- Listener processing no longer fails with `eventId` null when consuming runtime Kafka traffic.
- Event-info `race_view`/`pool_view` populated in INT-001 flow.

## Verification
- `mvn -pl event-info-service/event-info-messaging-adapter -am test`
- `./scripts/run_int001_happy_path.sh`
- `./scripts/check_eventinfo_projection_freshness.sh`

## Stop Conditions
- Upstream event payload shapes differ across topics in incompatible ways that require broader contract normalization.
- Fix requires changing canonical event contracts beyond parser adaptation.

## Delivered
1. Updated `KafkaEventInfoListener` deserialization to accept both:
   - raw canonical envelope JSON
   - Debezium-wrapped records (`{"schema":...,"payload":{...envelope...}}`)
2. Added handling for missing runtime event projections required by INT-001:
   - `race.closed.v1` transitions race phase to `CLOSED`
   - `pool.activated.v1` creates race/pool binding for downstream settlement projection
3. Expanded listener tests to cover Debezium-wrapped envelope and pool activation + settlement path.

## Execution Outcome
1. `mvn -pl event-info-service/event-info-messaging-adapter -am test` passed.
2. `./scripts/run_int001_happy_path.sh` passed with `[INT-001] SUCCESS`.
3. `./scripts/check_eventinfo_projection_freshness.sh` passed:
   - `latestRaceUpdatedAt` and `latestPoolSettlementUpdatedAt` populated
   - `freshnessLagSeconds` within threshold
   - `pass=true`
