package com.zero.notification.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.infrastructure.outbox.OutboxEventWriter;
import com.zero.notification.application.port.output.NotificationEventPublisher;
import com.zero.notification.domain.event.NotificationDispatchedEvent;
import com.zero.notification.domain.event.NotificationDomainEvent;
import com.zero.notification.domain.event.NotificationFailedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class KafkaNotificationEventPublisher implements NotificationEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaNotificationEventPublisher.class);
    private static final String SOURCE_SERVICE = "notification-service";
    private static final String AGGREGATE_TYPE = "notification";

    private final OutboxEventWriter outboxEventWriter;

    public KafkaNotificationEventPublisher(OutboxEventWriter outboxEventWriter) {
        this.outboxEventWriter = outboxEventWriter;
    }

    @Override
    public void publishAll(List<NotificationDomainEvent> events) {
        for (NotificationDomainEvent event : events) {
            OutboundMessage message = mapEvent(event);
            if (message == null) {
                continue;
            }
            outboxEventWriter.persist(AGGREGATE_TYPE, message.key(), message.topic(), message.envelope());
            log.debug("Persisted notification event {} for topic {}", event.getClass().getSimpleName(), message.topic());
        }
    }

    private OutboundMessage mapEvent(NotificationDomainEvent event) {
        if (event instanceof NotificationDispatchedEvent(
                java.util.UUID eventId, java.util.UUID notificationId,
                com.zero.notification.domain.model.NotificationChannel channel, String recipient, Instant occurredAt
        )) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("notificationId", notificationId);
            payload.put("channel", channel);
            payload.put("recipient", recipient);
            return new OutboundMessage(
                    KafkaTopics.NOTIFICATION_EVENTS,
                    notificationId.toString(),
                    envelope("notification-dispatched", eventId.toString(), notificationId.toString(), occurredAt, payload)
            );
        }
        if (event instanceof NotificationFailedEvent(
                java.util.UUID eventId, java.util.UUID notificationId,
                com.zero.notification.domain.model.NotificationChannel channel, String reason, Instant occurredAt
        )) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("notificationId", notificationId);
            payload.put("channel", channel);
            payload.put("reason", reason);
            return new OutboundMessage(
                    KafkaTopics.NOTIFICATION_EVENTS,
                    notificationId.toString(),
                    envelope("notification-failed", eventId.toString(), notificationId.toString(), occurredAt, payload)
            );
        }
        return null;
    }

    private EventEnvelope<Map<String, Object>> envelope(String eventType,
                                                        String eventId,
                                                        String correlationId,
                                                        Instant occurredAt,
                                                        Map<String, Object> payload) {
        return EventEnvelope.<Map<String, Object>>builder(
                        eventId,
                        eventType,
                        "v1",
                        occurredAt,
                        SOURCE_SERVICE,
                        payload)
                .correlationId(correlationId)
                .partitionKey(correlationId)
                .producedAt(Instant.now())
                .build();
    }

    private record OutboundMessage(String topic, String key, EventEnvelope<Map<String, Object>> envelope) {
    }
}
