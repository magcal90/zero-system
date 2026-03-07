# Shared Infrastructure Modules

This summary tracks the reusable infrastructure libraries that services can depend on when wiring messaging, outbox, and other cross-cutting concerns.

## Kafka Auto-Config

Module: `infrastructure/kafka/*`

- `kafka-config-data` exposes `KafkaClusterProperties` bound to `zero.kafka.*`.
- `kafka-producer` autoconfigures a `KafkaTemplate<String, byte[]>` plus `KafkaEventPublisher`.
- `kafka-consumer` wires a `KafkaAdmin`, `ConsumerFactory`, and shared `ConcurrentKafkaListenerContainerFactory`.
- Topics can be declared via `zero.kafka.topics.<key>.{name,partitions,replication-factor}`.
- Security (SASL) and producer tuning (acks, idempotence) are provided through nested properties.

### Example application settings

```yaml
zero:
  kafka:
    bootstrap-servers:
      - ${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}
    client-id-prefix: wagering-service
    consumer:
      group-id-prefix: wagering-service
      concurrency: 3
      auto-offset-reset: earliest
    topics:
      bet-events:
        name: zero.wagering.evt.v1
      wallet-events:
        name: zero.wallet.evt.v1
```

Topic names must follow `docs/contracts/events/EVENT-GOVERNANCE.md`; active topics come from `docs/contracts/events/event-catalog.yaml`.

## Outbox Framework

Module: `infrastructure/outbox-framework`

- Registers `OutboxMessageWriter` which persists envelopes to the shared outbox table.
- Uses `OutboxEventSerializer` (Jackson-backed) to capture the complete `EventEnvelope`.
- Controlled via `zero.outbox.*` properties (enabled flag, batch size, poll interval).
- Designed to be composed in gateways: persist with `OutboxMessageWriter` then delegate to a real publisher.

### Typical usage

```java
@Component
class SagaEventPublisher {

    private final OutboxMessageWriter outboxWriter;
    private final KafkaEventGateway delegate;

    void publish(EventEnvelope<?> envelope, String aggregateType, String aggregateId) {
        outboxWriter.persist(aggregateType, aggregateId, envelope);
        delegate.publish(envelope);
    }
}
```

## Integration Checklist

1. Add the required module to the service pom (`kafka-producer`, `kafka-consumer`, `outbox-framework`).
2. Provide `zero.kafka.*` settings in the service `application.yml`. At minimum configure `bootstrap-servers`, `client-id-prefix`, and consumer `group-id-prefix`.
3. (Optional) Declare topics under `zero.kafka.topics` so the shared `KafkaAdmin` can ensure they exist.
4. Enable the outbox by configuring `zero.outbox.enabled=true` and persist envelopes through `OutboxMessageWriter`.
5. Reference the shared modules in tests via `ApplicationContextRunner` or inject the auto-configured beans directly.
