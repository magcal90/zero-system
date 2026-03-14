# Shared Infrastructure Modules

This summary tracks the reusable infrastructure libraries that services can depend on when wiring messaging, outbox, and other cross-cutting concerns.

## Interaction Rule

Zero Project uses a simple platform rule for service interaction design:

- Use events for cross-service business state propagation.
- Use synchronous RPC only where a service needs an immediate authoritative answer.
- Prefer event-driven projections or local replicated state over synchronous fetches where eventual consistency is acceptable.

In practice:

- `Debezium + outbox + Kafka` covers "something happened" propagation.
- `gRPC` is reserved for "do this now and tell me immediately whether it is allowed or completed" boundaries.

Decision boundaries are synchronous only when all of the following are true:

- the caller must decide immediately
- failure must be known immediately
- the user or workflow is blocked
- stale data is dangerous
- financial or regulatory impact exists

Otherwise, business state propagation is asynchronous.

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

- Registers `OutboxEventWriter` for services using the canonical `outbox_event` table.
- Uses `OutboxEventSerializer` (Jackson-backed) to capture the complete `EventEnvelope`.
- Controlled via `zero.outbox.*` properties (enabled flag, batch size, poll interval).
- Designed to be composed in gateways that persist `topic`, `payload`, and `headers` for Debezium CDC publication.

### Typical usage

```java
@Component
class SagaEventPublisher {

    private final OutboxEventWriter outboxWriter;

    void publish(EventEnvelope<?> envelope, String aggregateType, String aggregateId, String topic) {
        outboxWriter.persist(aggregateType, aggregateId, topic, envelope);
    }
}
```

## Integration Checklist

1. Add the required module to the service pom (`kafka-producer`, `kafka-consumer`, `outbox-framework`).
2. Provide `zero.kafka.*` settings in the service `application.yml`. At minimum configure `bootstrap-servers`, `client-id-prefix`, and consumer `group-id-prefix`.
3. (Optional) Declare topics under `zero.kafka.topics` so the shared `KafkaAdmin` can ensure they exist.
4. Enable the outbox by configuring `zero.outbox.enabled=true` and persist envelopes through `OutboxEventWriter`.
5. Register the service in [`infra/debezium/connectors/manifest.yaml`](../../infra/debezium/connectors/manifest.yaml) and add the matching connector JSON under [`infra/debezium/connectors/`](../../infra/debezium/connectors/).
6. Reference the shared modules in tests via `ApplicationContextRunner` or inject the auto-configured beans directly.
