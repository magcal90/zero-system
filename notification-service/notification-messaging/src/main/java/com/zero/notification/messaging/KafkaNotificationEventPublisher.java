package com.zero.notification.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.notification.application.port.out.NotificationEventPublisher;
import com.zero.notification.domain.event.NotificationDispatchedEvent;
import com.zero.notification.domain.event.NotificationDomainEvent;
import com.zero.notification.domain.event.NotificationFailedEvent;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class KafkaNotificationEventPublisher implements NotificationEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaNotificationEventPublisher.class);
    private static final String SOURCE_SERVICE = "notification-service";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public KafkaNotificationEventPublisher(KafkaTemplate<String, String> kafkaTemplate,
                                           ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publishAll(List<NotificationDomainEvent> events) {
        for (NotificationDomainEvent event : events) {
            OutboundMessage message = mapEvent(event);
            if (message == null) {
                continue;
            }
            try {
                String payload = objectMapper.writeValueAsString(message.envelope());
                kafkaTemplate.send(new ProducerRecord<>(message.topic(), message.key(), payload));
                log.debug("Published notification event {} to {}", event.getClass().getSimpleName(), message.topic());
            } catch (JsonProcessingException e) {
                log.error("Failed to serialize notification event {}", event, e);
            }
        }
    }

    private OutboundMessage mapEvent(NotificationDomainEvent event) {
        if (event instanceof NotificationDispatchedEvent dispatched) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("notificationId", dispatched.notificationId());
            payload.put("channel", dispatched.channel());
            payload.put("recipient", dispatched.recipient());
            return new OutboundMessage(
                    "notification.dispatched",
                    dispatched.notificationId().toString(),
                    envelope("notification.dispatched", dispatched.eventId(), dispatched.occurredAt(), payload)
            );
        }
        if (event instanceof NotificationFailedEvent failed) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("notificationId", failed.notificationId());
            payload.put("channel", failed.channel());
            payload.put("reason", failed.reason());
            return new OutboundMessage(
                    "notification.failed",
                    failed.notificationId().toString(),
                    envelope("notification.failed", failed.eventId(), failed.occurredAt(), payload)
            );
        }
        return null;
    }

    private EventEnvelope envelope(String eventType, UUID eventId, Instant occurredAt, Map<String, Object> payload) {
        return new EventEnvelope(eventId, eventType, occurredAt, SOURCE_SERVICE, null, null, payload);
    }

    private record OutboundMessage(String topic, String key, EventEnvelope envelope) {
    }
}
