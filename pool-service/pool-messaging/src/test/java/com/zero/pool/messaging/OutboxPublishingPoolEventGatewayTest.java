package com.zero.pool.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.pool.PoolUpdatedData;
import com.zero.infrastructure.outbox.OutboxMessageWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class OutboxPublishingPoolEventGatewayTest {

    private RecordingOutboxWriter outboxWriter;
    private RecordingKafkaEventPublisher kafkaEventPublisher;
    private OutboxPublishingPoolEventGateway gateway;

    @BeforeEach
    void setUp() {
        outboxWriter = new RecordingOutboxWriter();
        kafkaEventPublisher = new RecordingKafkaEventPublisher();
        gateway = new OutboxPublishingPoolEventGateway(outboxWriter, kafkaEventPublisher);
    }

    @Test
    void persistsPoolUpdatedEvents() {
        PoolUpdatedData payload = new PoolUpdatedData(
                "pool-1",
                "WIN",
                BigDecimal.TEN,
                Map.of("1", BigDecimal.TEN),
                Instant.parse("2025-01-01T00:00:00Z")
        );
        EventEnvelope<PoolUpdatedData> envelope = new EventEnvelope<>(
                "evt-1",
                "pool.updated.v1",
                "v1",
                Instant.parse("2025-01-01T00:00:00Z"),
                "pool-1",
                "pool-service",
                payload
        );

        gateway.publishPoolUpdated(envelope);

        verifyPersistedWithoutKafkaPublish(KafkaTopics.POOL_EVENTS, "pool-1", envelope);
    }

    @Test
    void persistsPoolSnapshotEvents() {
        PoolSnapshotData payload = new PoolSnapshotData(
                "pool-2",
                "race-9",
                "WIN",
                BigDecimal.valueOf(25),
                BigDecimal.valueOf(20),
                Map.of(1, BigDecimal.valueOf(20)),
                "LOCKED",
                Instant.parse("2025-01-02T00:00:00Z"),
                5L,
                "HKD",
                BigDecimal.valueOf(0.18)
        );
        EventEnvelope<PoolSnapshotData> envelope = new EventEnvelope<>(
                "evt-2",
                "pool.snapshot.v1",
                "v1",
                Instant.parse("2025-01-02T00:00:00Z"),
                "pool-2",
                "pool-service",
                payload
        );

        gateway.publishPoolSnapshot(envelope);

        verifyPersisted(KafkaTopics.POOL_EVENTS, "pool-2", envelope);
    }

    @Test
    void persistsBetRegisteredEvents() {
        BetRegisteredData payload = new BetRegisteredData(
                "bet-1",
                "ticket-1",
                "pool-1",
                "acct-1",
                BigDecimal.ONE,
                1,
                BigDecimal.ONE,
                BigDecimal.ONE,
                "HKD",
                Instant.parse("2025-01-03T00:00:00Z")
        );
        EventEnvelope<BetRegisteredData> envelope = new EventEnvelope<>(
                "evt-3",
                "betting.bet.registered.v1",
                "v1",
                Instant.parse("2025-01-03T00:00:00Z"),
                "ticket-1",
                "pool-service",
                payload
        );

        gateway.publishBetRegistered(envelope);

        verifyPersisted(KafkaTopics.POOL_EVENTS, "bet-1", envelope);
    }

    @Test
    void persistsBetRejectedEvents() {
        BetRejectedData payload = new BetRejectedData(
                "bet-2",
                "ticket-2",
                "acct-9",
                "pool-9",
                com.zero.common.domain.events.bets.BetRejectedReason.POOL_CLOSED,
                "Pool closed",
                Instant.parse("2025-01-03T01:00:00Z")
        );
        EventEnvelope<BetRejectedData> envelope = new EventEnvelope<>(
                "evt-4",
                "betting.bet.rejected.v1",
                "v1",
                payload.rejectedAt(),
                payload.betId(),
                "pool-service",
                payload
        );

        gateway.publishBetRejected(envelope);

        verifyPersistedWithoutKafkaPublish(KafkaTopics.POOL_EVENTS, "bet-2", envelope);
    }

    private void verifyPersisted(String aggregateType, String aggregateId, EventEnvelope<?> envelope) {
        assertThat(outboxWriter.aggregateType).isEqualTo(aggregateType);
        assertThat(outboxWriter.aggregateId).isEqualTo(aggregateId);
        assertThat(outboxWriter.envelope).isSameAs(envelope);
        assertThat(kafkaEventPublisher.topic).isEqualTo(aggregateType);
        assertThat(kafkaEventPublisher.envelope).isSameAs(envelope);
    }

    private void verifyPersistedWithoutKafkaPublish(String aggregateType, String aggregateId, EventEnvelope<?> envelope) {
        assertThat(outboxWriter.aggregateType).isEqualTo(aggregateType);
        assertThat(outboxWriter.aggregateId).isEqualTo(aggregateId);
        assertThat(outboxWriter.envelope).isSameAs(envelope);
        assertThat(kafkaEventPublisher.topic).isNull();
        assertThat(kafkaEventPublisher.envelope).isNull();
    }

    private static final class RecordingOutboxWriter extends OutboxMessageWriter {
        private String aggregateType;
        private String aggregateId;
        private EventEnvelope<?> envelope;

        RecordingOutboxWriter() {
            super(null, null);
        }

        @Override
        public void persist(String aggregateType, String aggregateId, EventEnvelope<?> envelope) {
            this.aggregateType = aggregateType;
            this.aggregateId = aggregateId;
            this.envelope = envelope;
        }
    }

    private static final class RecordingKafkaEventPublisher extends KafkaEventPublisher {
        private String topic;
        private EventEnvelope<?> envelope;

        RecordingKafkaEventPublisher() {
            super(null, null);
        }

        @Override
        public <T> void publish(String topic, EventEnvelope<T> envelope) {
            this.topic = topic;
            this.envelope = envelope;
        }
    }
}
