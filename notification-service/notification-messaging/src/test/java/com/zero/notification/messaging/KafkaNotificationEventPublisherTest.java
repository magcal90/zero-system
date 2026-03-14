package com.zero.notification.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.infrastructure.outbox.OutboxEventWriter;
import com.zero.notification.domain.event.NotificationDispatchedEvent;
import com.zero.notification.domain.event.NotificationFailedEvent;
import com.zero.notification.domain.model.NotificationChannel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaNotificationEventPublisherTest {

    private RecordingOutboxWriter outboxWriter;
    private KafkaNotificationEventPublisher publisher;

    @BeforeEach
    void setUp() {
        outboxWriter = new RecordingOutboxWriter();
        publisher = new KafkaNotificationEventPublisher(outboxWriter);
    }

    @Test
    void persistsNotificationDispatchedEvents() {
        NotificationDispatchedEvent event = new NotificationDispatchedEvent(
                UUID.randomUUID(),
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                NotificationChannel.EMAIL,
                "ops@zero.system",
                Instant.parse("2025-01-01T00:00:00Z")
        );

        publisher.publishAll(java.util.List.of(event));

        assertPersisted("11111111-1111-1111-1111-111111111111", "notification-dispatched");
        assertThat(outboxWriter.envelope.payload()).isInstanceOf(Map.class);
        assertThat(((Map<?, ?>) outboxWriter.envelope.payload()).get("recipient")).isEqualTo("ops@zero.system");
    }

    @Test
    void persistsNotificationFailedEvents() {
        NotificationFailedEvent event = new NotificationFailedEvent(
                UUID.randomUUID(),
                UUID.fromString("22222222-2222-2222-2222-222222222222"),
                NotificationChannel.SMS,
                "Gateway timeout",
                Instant.parse("2025-01-01T00:00:00Z")
        );

        publisher.publishAll(java.util.List.of(event));

        assertPersisted("22222222-2222-2222-2222-222222222222", "notification-failed");
        assertThat(((Map<?, ?>) outboxWriter.envelope.payload()).get("reason")).isEqualTo("Gateway timeout");
    }

    private void assertPersisted(String aggregateId, String eventType) {
        assertThat(outboxWriter.aggregateType).isEqualTo("notification");
        assertThat(outboxWriter.aggregateId).isEqualTo(aggregateId);
        assertThat(outboxWriter.topic).isEqualTo(KafkaTopics.NOTIFICATION_EVENTS);
        assertThat(outboxWriter.envelope.eventType()).isEqualTo(eventType);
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
