package com.zero.notification.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.notification.application.config.NotificationChannelSettings;
import com.zero.notification.application.port.in.command.ScheduleNotificationCommand;
import com.zero.notification.application.service.NotificationService;
import com.zero.notification.domain.model.NotificationChannel;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Component
public class KafkaNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(KafkaNotificationListener.class);

    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;
    private final NotificationChannelSettings channelSettings;

    public KafkaNotificationListener(ObjectMapper objectMapper,
                                     NotificationService notificationService,
                                     NotificationChannelSettings channelSettings) {
        this.objectMapper = objectMapper;
        this.notificationService = notificationService;
        this.channelSettings = channelSettings;
    }

    @KafkaListener(topics = {"workflow.completed", "workflow.failed"}, groupId = "notification-service")
    public void consume(@Payload String message, ConsumerRecord<String, String> record) {
        try {
            EventEnvelope envelope = objectMapper.readValue(message, EventEnvelope.class);
            dispatch(envelope);
        } catch (JsonProcessingException e) {
            log.error("Failed to parse notification event from {}: {}", record.topic(), e.getMessage(), e);
        } catch (Exception e) {
            log.error("Failed to handle notification event: {}", e.getMessage(), e);
        }
    }

    private void dispatch(EventEnvelope envelope) {
        Map<String, Object> payload = envelope.payload();
        if (payload == null) {
            log.debug("Payload missing for event type {}", envelope.eventType());
            return;
        }
        switch (envelope.eventType()) {
            case "workflow.completed" -> {
                String workflowId = safeString(payload.get("workflowId"));
                scheduleNotification(workflowId,
                        channelSettings.emailRecipient(),
                        NotificationChannel.EMAIL,
                        "Workflow %s completed successfully".formatted(workflowId),
                        envelope.occurredAt());
                scheduleNotification(workflowId,
                        channelSettings.webhookEndpoint(),
                        NotificationChannel.WEBHOOK,
                        "Workflow %s completed successfully".formatted(workflowId),
                        envelope.occurredAt());
            }
            case "workflow.failed" -> {
                String workflowId = safeString(payload.get("workflowId"));
                String reason = safeString(payload.get("reason"));
                scheduleNotification(workflowId,
                        channelSettings.emailRecipient(),
                        NotificationChannel.EMAIL,
                        "Workflow %s failed: %s".formatted(workflowId, reason),
                        envelope.occurredAt());
                scheduleNotification(workflowId,
                        channelSettings.smsRecipient(),
                        NotificationChannel.SMS,
                        "Workflow %s failed: %s".formatted(workflowId, reason),
                        envelope.occurredAt());
                scheduleNotification(workflowId,
                        channelSettings.webhookEndpoint(),
                        NotificationChannel.WEBHOOK,
                        "Workflow %s failed: %s".formatted(workflowId, reason),
                        envelope.occurredAt());
            }
            default -> log.debug("Ignoring unsupported event type {}", envelope.eventType());
        }
    }

    private void scheduleNotification(String workflowId,
                                       String recipient,
                                       NotificationChannel channel,
                                       String message,
                                       Instant occurredAt) {
        if (workflowId == null || workflowId.isBlank()) {
            log.warn("Workflow id missing for notification via {}", channel);
            return;
        }
        if (recipient == null || recipient.isBlank()) {
            log.warn("Recipient missing for channel {} on workflow {}", channel, workflowId);
            return;
        }
        UUID workflowUuid;
        try {
            workflowUuid = UUID.fromString(workflowId);
        } catch (IllegalArgumentException ex) {
            log.warn("Invalid workflow id {} for channel {}", workflowId, channel);
            return;
        }
        ScheduleNotificationCommand command = new ScheduleNotificationCommand(
                workflowUuid,
                channel,
                recipient,
                message,
                occurredAt
        );
        notificationService.scheduleNotification(command);
    }

    private UUID uuid(Object value) {
        if (value instanceof UUID uuid) {
            return uuid;
        }
        if (value instanceof String str && !str.isBlank()) {
            return UUID.fromString(str);
        }
        throw new IllegalArgumentException("Value %s is not a UUID".formatted(value));
    }

    private String safeString(Object value) {
        return value == null ? "" : value.toString();
    }
}
