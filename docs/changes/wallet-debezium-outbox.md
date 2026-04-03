# Wallet Service Debezium Outbox Migration

## Summary
`wallet-service` now uses a Debezium CDC outbox write model for wallet domain events. Wallet debit/credit/refund flows persist an `outbox_event` row in the same transaction as wallet state changes. Kafka publication is delegated to Debezium Kafka Connect.

## What Changed
- Added a wallet outbox entity and repository:
  - `OutboxEventEntity` mapped to `outbox_event`
  - `OutboxEventRepository` for persistence/verification
- Added Flyway migration `V002__create_outbox_event_table.sql` in `wallet-persistence-adapter` to create `outbox_event` with:
  - `id` (UUID PK)
  - `aggregate_type`, `aggregate_id`, `event_type`, `topic`
  - `payload`, `headers`
  - `created_at`
  - indexes on `created_at` and `aggregate_id`
- Updated `OutboxPublishingWalletEventGateway` to persist outbox rows directly (no producer call), using canonical topic constants from `KafkaTopics`.
- Payload now stores the event envelope JSON used by existing contracts; headers JSON includes `eventId`, `correlationId`, `causationId` and related metadata when present.

## What Was Removed/Disabled
- Removed direct wallet event publisher class:
  - `KafkaWalletEventGateway`
- Removed polling outbox publisher job:
  - `WalletOutboxPublisher`
- Removed scheduling enablement from `WalletApplication` (`@EnableScheduling` no longer present).

## Tests
- Updated wallet messaging unit test to assert outbox persistence details:
  - topic
  - event type
  - non-empty JSON payload
  - created timestamp
- Updated wallet integration test to execute debit operation through `WalletApplicationService` and verify an `outbox_event` row is inserted with expected values.

## Operational Notes
- After this change, wallet-service should not publish wallet domain events directly to Kafka.
- Debezium connector configuration (outside this change) should capture `outbox_event` and route to topic from the `topic` column.
