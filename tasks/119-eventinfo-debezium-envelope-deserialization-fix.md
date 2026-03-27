# Task 119: Event-Info Debezium Envelope Deserialization Fix

## Status
Planned.

## Goal
Make `event-info-service` consume Debezium outbox topic records correctly so projection tables are populated in INT-001 and freshness checks pass.

## Scope
1. Update `KafkaEventInfoListener` to parse Debezium `{"schema":...,"payload":...}` records and extract the inner event envelope safely.
2. Keep compatibility with direct raw envelope payloads used by targeted unit tests or dev tooling where needed.
3. Add/adjust tests covering both Debezium-wrapped and raw envelope message shapes.

## Source Of Truth
1. `event-info-service/event-info-messaging/src/main/java/com/zero/eventinfo/messaging/KafkaEventInfoListener.java`
2. `event-info-service/event-info-messaging/src/test/java/com/zero/eventinfo/messaging/KafkaEventInfoListenerTest.java`
3. `scripts/run_int001_happy_path.sh`
4. `scripts/check_eventinfo_projection_freshness.sh`

## Deliverables
- Robust deserialization path for Debezium outbox records.
- Listener processing no longer fails with `eventId` null when consuming runtime Kafka traffic.
- Event-info `race_view`/`pool_view` populated in INT-001 flow.

## Verification
- `mvn -pl event-info-service/event-info-messaging -am test`
- `./scripts/run_int001_happy_path.sh`
- `./scripts/check_eventinfo_projection_freshness.sh`

## Stop Conditions
- Upstream event payload shapes differ across topics in incompatible ways that require broader contract normalization.
- Fix requires changing canonical event contracts beyond parser adaptation.
