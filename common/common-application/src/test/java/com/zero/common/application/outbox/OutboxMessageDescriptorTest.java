package com.zero.common.application.outbox;

import com.zero.common.domain.events.EventEnvelope;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OutboxMessageDescriptorTest {

    @Test
    void buildsDescriptorFromEnvelope() {
        EventEnvelope<String> envelope = EventEnvelope.<String>builder(
                        UUID.randomUUID().toString(),
                        "betting.bet.placed.v1",
                        "v1",
                        Instant.parse("2025-01-01T00:00:00Z"),
                        "wagering-service",
                        "{}")
                .correlationId("corr-123")
                .build();

        OutboxMessageDescriptor descriptor = OutboxMessageDescriptor.from(
                "bet.events",
                "bet-123",
                envelope,
                e -> "{\"eventId\":\"" + e.eventId() + "\"}"
        );

        assertThat(descriptor.aggregateType()).isEqualTo("bet.events");
        assertThat(descriptor.aggregateId()).isEqualTo("bet-123");
        assertThat(descriptor.metadata().eventType()).isEqualTo("betting.bet.placed.v1");
        assertThat(descriptor.metadata().correlationId()).isEqualTo("corr-123");
        assertThat(descriptor.payload()).contains(envelope.eventId());
    }
}
