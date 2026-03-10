# Pool Service Debezium Outbox Alignment

`pool-service` now aligns with the CDC outbox standard for wagering-related write paths. Pool registration and lifecycle flows persist domain events to the shared outbox in the same transaction as pool state changes, and Kafka publication is delegated to Debezium CDC.

## What changed

- Removed the service-managed pool outbox relay job:
  - `PoolOutboxPublisher`
- Removed the direct Kafka event gateway for pool domain events:
  - `KafkaPoolEventGateway`
- Kept `OutboxPublishingPoolEventGateway` as the only `PoolEventGateway` implementation used by business services.

## Behavioral impact

- Pool write paths no longer publish domain events directly from service code.
- Wagering remains the saga orchestrator; pool continues to respond asynchronously through outbox-backed events.
- Debezium connector configuration should capture the pool outbox table and route to the topic stored on each row.

## Verification

- Pool messaging tests should assert outbox persistence, not direct Kafka sends.
- Cross-service wagering flow remains saga-driven:
  - Wagering writes wallet/pool requests to outbox
  - Wallet and pool write their responses to outbox
  - Debezium CDC publishes all rows to Kafka
