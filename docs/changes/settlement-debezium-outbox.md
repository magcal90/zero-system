# Settlement Service Debezium Outbox Migration

## Summary
`settlement-service` now uses a Debezium CDC outbox write model for settlement domain events and wallet command events. Settlement flows persist `outbox_event` rows transactionally and no longer publish those events directly to Kafka from service code.

## What Changed
- Added settlement outbox entity/repository:
  - `OutboxEventEntity` (`outbox_event`)
  - `OutboxEventRepository`
- Added Flyway migration in `settlement-persistence-adapter`:
  - `V001__create_outbox_event_table.sql`
- Updated event gateways to persist outbox rows only:
  - `OutboxPublishingSettlementEventGateway`
  - `OutboxPublishingWalletSettlementGateway`
- Outbox rows now include:
  - topic (from canonical `KafkaTopics` constants)
  - event_type
  - payload (JSON envelope)
  - headers JSON (event/correlation/causation metadata)
  - created_at
- Added transactional boundaries on settlement operations that emit events:
  - `SettlementProcessingService#settle(...)`
  - `DividendDeclarationService#declare(...)`

## What Was Removed
- Removed direct settlement event publisher:
  - `KafkaSettlementEventGateway`

## Tests
- Updated settlement messaging unit tests to assert outbox rows and no direct Kafka publish path.
- Added integration test in settlement application that executes settlement flow and asserts outbox row insertion.

## Operational Notes
- Debezium connector (infra config) should capture `outbox_event` for settlement DB and route to topic from the `topic` column.
