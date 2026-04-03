package com.zero.pool.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.pool.PoolRegisterAcceptedData;
import com.zero.common.domain.events.pool.PoolRegisterRejectedData;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.pool.PoolTotalsUpdatedData;
import com.zero.common.domain.events.pool.PoolUpdatedData;
import com.zero.infrastructure.outbox.OutboxEventWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class OutboxPublishingPoolEventGatewayTest {

    private RecordingOutboxWriter outboxWriter;
    private OutboxPublishingPoolEventGateway gateway;

    @BeforeEach
    void setUp() {
        outboxWriter = new RecordingOutboxWriter();
        gateway = new OutboxPublishingPoolEventGateway(outboxWriter);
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

        verifyPersisted("pool", "pool-1", KafkaTopics.POOL_EVENTS, envelope);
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

        verifyPersisted("pool", "pool-2", KafkaTopics.POOL_EVENTS, envelope);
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

        verifyPersisted("bet", "bet-1", KafkaTopics.POOL_EVENTS, envelope);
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

        verifyPersisted("bet", "bet-2", KafkaTopics.POOL_EVENTS, envelope);
    }

    @Test
    void persistsPoolRegisterAcceptedEvents() {
        PoolRegisterAcceptedData payload = new PoolRegisterAcceptedData(
                "bet-1",
                "ticket-1",
                "pool-1",
                "WIN",
                "acct-1",
                "HKD",
                1,
                BigDecimal.ONE,
                BigDecimal.TEN,
                BigDecimal.TEN,
                Instant.parse("2025-01-03T02:00:00Z"),
                java.util.List.of(new PoolRegisterAcceptedData.SelectionStake("1", BigDecimal.TEN))
        );
        EventEnvelope<PoolRegisterAcceptedData> envelope = new EventEnvelope<>(
                "evt-5",
                "pool.register.accepted.v1",
                "v1",
                Instant.parse("2025-01-03T02:00:00Z"),
                "ticket-1",
                "pool-service",
                payload
        );

        gateway.publishPoolRegisterAccepted(envelope);

        verifyPersisted("pool", "pool-1", KafkaTopics.POOL_EVENTS, envelope);
    }

    @Test
    void persistsPoolRegisterRejectedEvents() {
        PoolRegisterRejectedData payload = new PoolRegisterRejectedData(
                "bet-1",
                "ticket-1",
                "pool-1",
                "POOL_CLOSED",
                "Pool closed",
                Instant.parse("2025-01-03T02:00:00Z")
        );
        EventEnvelope<PoolRegisterRejectedData> envelope = new EventEnvelope<>(
                "evt-6",
                "pool.register.rejected.v1",
                "v1",
                Instant.parse("2025-01-03T02:00:00Z"),
                "ticket-1",
                "pool-service",
                payload
        );

        gateway.publishPoolRegisterRejected(envelope);

        verifyPersisted("pool", "pool-1", KafkaTopics.POOL_EVENTS, envelope);
    }

    @Test
    void persistsPoolTotalsUpdatedEvents() {
        PoolTotalsUpdatedData payload = new PoolTotalsUpdatedData(
                "pool-3",
                "WIN",
                BigDecimal.valueOf(25),
                BigDecimal.valueOf(25),
                Map.of("1", BigDecimal.valueOf(25)),
                "HKD",
                Instant.parse("2025-01-03T03:00:00Z")
        );
        EventEnvelope<PoolTotalsUpdatedData> envelope = new EventEnvelope<>(
                "evt-7",
                "pool.totals.updated.v1",
                "v1",
                Instant.parse("2025-01-03T03:00:00Z"),
                "pool-3",
                "pool-service",
                payload
        );

        gateway.publishPoolTotalsUpdated(envelope);

        verifyPersisted("pool", "pool-3", KafkaTopics.POOL_EVENTS, envelope);
    }

    private void verifyPersisted(String aggregateType, String aggregateId, String topic, EventEnvelope<?> envelope) {
        assertThat(outboxWriter.aggregateType).isEqualTo(aggregateType);
        assertThat(outboxWriter.aggregateId).isEqualTo(aggregateId);
        assertThat(outboxWriter.topic).isEqualTo(topic);
        assertThat(outboxWriter.envelope).isSameAs(envelope);
    }

    private static final class RecordingOutboxWriter extends OutboxEventWriter {
        private String aggregateType;
        private String aggregateId;
        private String topic;
        private EventEnvelope<?> envelope;

        RecordingOutboxWriter() {
            super(null, null, null);
        }

        @Override
        public void persist(String aggregateType, String aggregateId, String topic, EventEnvelope<?> envelope) {
            this.aggregateType = aggregateType;
            this.aggregateId = aggregateId;
            this.topic = topic;
            this.envelope = envelope;
        }
    }
}
