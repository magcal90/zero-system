# Zero MVP Architecture Techniques Showcase

This document explains how the Zero horse-racing MVP applies:
- Clean Architecture
- DDD
- Saga pattern
- Kafka event-driven architecture (EDA)
- Transactional outbox + CDC (Debezium)
- JPA + PostgreSQL

## 1) Clean Architecture in practice

The code is split by intent:
- `*-api`: delivery adapter (REST/gRPC), request/response mapping, web configuration
- `*-usecase`: use-case orchestration and application flow
- `*-domain-core`: business rules and domain model
- `*-persistence-adapter` / `*-messaging-adapter`: adapters to DB/Kafka/outbox

High-level dependency direction:

```mermaid
flowchart LR
  UI[REST/gRPC/Kafka listeners] --> APP[Application Service]
  APP --> DOMAIN[Domain Model + Policies]
  APP --> PORTS[Ports/Interfaces]
  ADAPTERS[DB/Kafka/Outbox Adapters] --> PORTS
```

Example: application composes domain service + ports (dependency inversion):

```java
// wagering-api/.../WageringApplicationConfiguration.java
@Bean
public PlaceBetApplicationService placeBetApplicationService(
        BetPlacementService betPlacementService,
        TicketRepository ticketRepository,
        BetPlacementSagaRepository sagaRepository,
        WageringEventGateway eventGateway,
        PoolAvailabilityService poolAvailabilityService,
        IdempotencyRecordRepository idempotencyRecordRepository,
        Clock wageringClock,
        @Value("${wagering.idempotency.ttl:PT10M}") Duration idempotencyTtl) {
    return new PlaceBetApplicationService(
            betPlacementService, ticketRepository, sagaRepository, eventGateway,
            poolAvailabilityService, wageringClock, idempotencyRecordRepository, idempotencyTtl);
}
```

Port and adapter example:

```java
// wagering-domain/.../WageringEventGateway.java (port)
public interface WageringEventGateway {
    void publishWalletDebitRequested(EventEnvelope<WalletDebitRequestedData> envelope);
    void publishPoolRegistrationRequested(EventEnvelope<PoolRegistrationRequestedData> envelope);
}
```

```java
// wagering-messaging-adapter/.../OutboxPublishingWageringEventGateway.java (adapter)
@Override
@Transactional
public void publishWalletDebitRequested(EventEnvelope<WalletDebitRequestedData> envelope) {
    outboxWriter.persist("wallet", envelope.payload().walletId(), KafkaTopics.WALLET_COMMANDS, envelope);
}
```

## 2) DDD in practice

DDD concepts are explicit in bounded contexts (`wagering`, `pool`, `dividend`, `settlement`, `wallet`).

Example aggregate with domain invariants and lifecycle transitions:

```java
// pool-domain-core/.../PoolDefinition.java
public final class PoolDefinition {
    public PoolDefinition activate() {
        if (status == PoolStatus.CANCELLED) throw new IllegalStateException("Cancelled pool cannot be activated");
        if (status == PoolStatus.RESULTED) throw new IllegalStateException("Resulted pool cannot be re-activated");
        status = PoolStatus.ACTIVE;
        touch();
        return this;
    }

    public PoolDefinition lock() {
        ensureTransitionAllowed();
        status = PoolStatus.LOCKED;
        touch();
        return this;
    }
}
```

## 3) Saga pattern in practice

Bet placement is modeled as a multi-step saga with explicit state and compensations.

Saga state model:

```java
// wagering-domain/.../BetPlacementSaga.java
public record BetPlacementSaga(..., BetPlacementSagaStatus status, ..., String failureReason) {
    public BetPlacementSaga markDebitConfirmed(String updatedWalletId, Instant occurredAt) { ... }
    public BetPlacementSaga markRefundRequested(String reason, Instant at) { ... }
    public BetPlacementSaga markFailure(String reason, Instant at) { ... }
}
```

Saga event choreography (simplified):

```mermaid
sequenceDiagram
  participant W as Wagering
  participant K as Kafka
  participant Wa as Wallet
  participant P as Pool
  W->>K: wallet.debit-requested + pool.register.requested
  K->>Wa: wallet debit command
  Wa->>K: wallet debited OR debit-failed
  K->>P: pool register command
  P->>K: bet registered OR bet rejected
  K->>W: finalizes ticket OR requests refund
```

## 4) Kafka EDA in practice

Services consume domain events/commands with typed envelopes and `@KafkaListener`.

```java
// settlement-messaging-adapter/.../DividendDeclaredConsumer.java
@KafkaListener(topics = KafkaTopics.DIVIDEND_EVENTS, groupId = "settlement-dividend-declared")
public void onMessage(@Payload byte[] payload) {
    EventEnvelope<DividendDeclaredData> envelope = jsonEnvelopeReader.fromJson(payload, DividendDeclaredData.class);
    if (!"betting.dividend.declared.v1".equals(envelope.eventType())) return;
    consume(envelope);
}
```

Canonical topic constants:

```java
// common-api/.../KafkaTopics.java
public static final String WAGERING_EVENTS = "zero.wagering.evt.v1";
public static final String POOL_EVENTS = "zero.pool.evt.v1";
public static final String DIVIDEND_EVENTS = "zero.dividend.evt.v1";
public static final String SETTLEMENT_EVENTS = "zero.settlement.evt.v1";
public static final String WALLET_COMMANDS = "zero.wallet.cmd.v1";
```

## 5) Outbox + Debezium CDC in practice

The system writes business state and integration events in the same DB transaction by persisting to `outbox_event`; Debezium then routes to Kafka.

Outbox table:

```sql
-- settlement-persistence-adapter/.../V001__create_outbox_event_table.sql
CREATE TABLE IF NOT EXISTS outbox_event (
    id UUID PRIMARY KEY,
    aggregate_type VARCHAR(255) NOT NULL,
    aggregate_id VARCHAR(255) NOT NULL,
    event_type VARCHAR(255) NOT NULL,
    topic VARCHAR(255) NOT NULL,
    payload TEXT NOT NULL,
    headers TEXT,
    created_at TIMESTAMP NOT NULL
);
```

JPA outbox entity:

```java
// settlement-persistence-adapter/.../OutboxEventEntity.java
@Entity
@Table(name = "outbox_event")
public class OutboxEventEntity {
    @Id private UUID id = UUID.randomUUID();
    @Column(name = "topic", nullable = false) private String topic;
    @Column(name = "payload", nullable = false, columnDefinition = "text") private String payload;
}
```

Debezium connector routing config:

```json
// ops/debezium/connectors/settlement-outbox.json
{
  "connector.class": "io.debezium.connector.postgresql.PostgresConnector",
  "table.include.list": "public.outbox_event",
  "transforms.outbox.type": "io.debezium.transforms.outbox.EventRouter",
  "transforms.outbox.route.by.field": "topic",
  "transforms.outbox.route.topic.replacement": "${routedByValue}"
}
```

## 6) JPA + PostgreSQL in practice

Data access uses JPA entities/repositories and PostgreSQL datasource configuration.

PostgreSQL datasource:

```yaml
# settlement-api/src/main/resources/application.yml
spring:
  datasource:
    url: ${SETTLEMENT_DB_URL:jdbc:postgresql://localhost:5432/settlement_service}
    username: ${SETTLEMENT_DB_USERNAME:settlement_service}
    password: ${SETTLEMENT_DB_PASSWORD:settlement_service}
    driver-class-name: org.postgresql.Driver
```

Domain persistence entity example:

```java
// settlement-persistence-adapter/.../BetSettlementEntity.java
@Entity
@Table(name = "bet_settlement",
       uniqueConstraints = @UniqueConstraint(
         name = "uk_bet_settlement_bet_pool_dividend_version",
         columnNames = {"bet_id", "pool_id", "dividend_version"}))
public class BetSettlementEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "bet_id", nullable = false)
    private String betId;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal payout;
}
```

## 7) MVP framing

For the horse-racing MVP flow (place bet -> pool registration -> dividend declaration -> settlement -> wallet payout):
- Clean Architecture keeps use-case logic independent from Kafka/JPA frameworks.
- DDD captures racing/pool/settlement invariants in aggregates and domain services.
- Saga coordinates multi-service consistency and compensation.
- Kafka EDA decouples services with canonical topic contracts.
- Outbox + Debezium gives durable, transactional event publication.
- JPA + PostgreSQL provides reliable transactional storage per service DB.
