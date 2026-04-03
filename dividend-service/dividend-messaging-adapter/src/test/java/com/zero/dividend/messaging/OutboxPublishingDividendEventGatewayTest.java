package com.zero.dividend.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.infrastructure.outbox.OutboxEventWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class OutboxPublishingDividendEventGatewayTest {

    private RecordingOutboxWriter outboxWriter;
    private OutboxPublishingDividendEventGateway gateway;

    @BeforeEach
    void setUp() {
        outboxWriter = new RecordingOutboxWriter();
        gateway = new OutboxPublishingDividendEventGateway(outboxWriter);
    }

    @Test
    void persistsDividendDeclaredEvents() {
        DividendDeclaredData payload = new DividendDeclaredData(
                "pool-1",
                "race-1",
                Instant.parse("2025-01-01T00:00:00Z"),
                Map.of(1, BigDecimal.valueOf(12.4)),
                "RULE_V1",
                "DOWN",
                "HKD",
                BigDecimal.ZERO,
                false,
                1,
                1,
                0
        );
        EventEnvelope<DividendDeclaredData> envelope = new EventEnvelope<>(
                "event-1",
                "betting.dividend.declared.v1",
                "v1",
                Instant.parse("2025-01-01T00:00:00Z"),
                "corr-1",
                "dividend-service",
                payload
        );

        gateway.publishDividendDeclared(envelope);

        assertThat(outboxWriter.aggregateType).isEqualTo("POOL");
        assertThat(outboxWriter.aggregateId).isEqualTo("pool-1");
        assertThat(outboxWriter.topic).isEqualTo(KafkaTopics.DIVIDEND_EVENTS);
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
