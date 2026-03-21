package com.zero.notification.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.race.RaceOpenedData;
import com.zero.common.domain.events.race.RaceResultCorrectedData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.common.domain.events.settlement.SettlementCompletedData;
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
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Component
public class KafkaNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(KafkaNotificationListener.class);
    private static final String EVENT_TYPE_RACE_OPENED = "race.opened.v1";
    private static final String EVENT_TYPE_RACE_RESULT_PUBLISHED = "race.result.published.v1";
    private static final String EVENT_TYPE_RACE_RESULT_CORRECTED = "race.result.corrected.v1";
    private static final String EVENT_TYPE_SETTLEMENT_COMPLETED = "betting.settlement.completed.v1";
    private static final String EVENT_TYPE_ROLL_BET_CONTINUED = "roll-bet.continued.v1";
    private static final String EVENT_TYPE_ROLL_BET_CONTINUED_LEGACY = "roll-bet-continued";
    private static final String EVENT_TYPE_ROLL_BET_COMPLETED = "roll-bet.completed.v1";
    private static final String EVENT_TYPE_ROLL_BET_COMPLETED_LEGACY = "roll-bet-completed";
    private static final int MAX_RECENT_DEDUP_KEYS = 10_000;

    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;
    private final NotificationChannelSettings channelSettings;
    private final Map<String, Boolean> dedupKeys = Collections.synchronizedMap(new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
            return size() > MAX_RECENT_DEDUP_KEYS;
        }
    });

    public KafkaNotificationListener(ObjectMapper objectMapper,
                                     NotificationService notificationService,
                                     NotificationChannelSettings channelSettings) {
        this.objectMapper = objectMapper;
        this.notificationService = notificationService;
        this.channelSettings = channelSettings;
    }

    @KafkaListener(
            topics = {KafkaTopics.ORCHESTRATOR_EVENTS, KafkaTopics.EVENT_EVENTS, KafkaTopics.SETTLEMENT_EVENTS},
            groupId = "notification-service"
    )
    public void consume(@Payload String message, ConsumerRecord<String, String> record) {
        try {
            EventEnvelope<Map<String, Object>> envelope = readEnvelope(message);
            validateEnvelope(envelope);
            dispatch(envelope);
        } catch (JsonProcessingException e) {
            log.error("Failed to parse notification event from {}: {}", record.topic(), e.getMessage(), e);
        } catch (Exception e) {
            log.error("Failed to handle notification event: {}", e.getMessage(), e);
        }
    }

    private EventEnvelope<Map<String, Object>> readEnvelope(String message) throws JsonProcessingException {
        JsonNode root = objectMapper.readTree(message);
        JsonNode envelopeNode = unwrapConnectPayload(root);
        JavaType envelopeType = objectMapper.getTypeFactory()
                .constructParametricType(EventEnvelope.class, Map.class);
        return objectMapper.convertValue(envelopeNode, envelopeType);
    }

    private JsonNode unwrapConnectPayload(JsonNode root) {
        if (root == null || !root.isObject()) {
            return root;
        }
        JsonNode payload = root.get("payload");
        if (payload != null
                && payload.isObject()
                && payload.has("eventId")
                && payload.has("eventType")
                && payload.has("eventVersion")) {
            return payload;
        }
        return root;
    }

    private void validateEnvelope(EventEnvelope<Map<String, Object>> envelope) {
        requireNonBlank(envelope.eventId(), "eventId");
        requireNonBlank(envelope.eventType(), "eventType");
        requireNonBlank(envelope.eventVersion(), "eventVersion");
        requireNonBlank(envelope.source(), "source");
        requireNonBlank(envelope.correlationId(), "correlationId");
        Objects.requireNonNull(envelope.occurredAt(), "occurredAt must not be null");
        Objects.requireNonNull(envelope.producedAt(), "producedAt must not be null");
        Objects.requireNonNull(envelope.payload(), "payload must not be null");
        if (!"v1".equals(envelope.eventVersion())) {
            throw new IllegalArgumentException("Unsupported eventVersion: " + envelope.eventVersion());
        }
    }

    private void requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
    }

    private void dispatch(EventEnvelope<Map<String, Object>> envelope) {
        Map<String, Object> payload = envelope.payload();
        if (payload == null) {
            log.debug("Payload missing for event type {}", envelope.eventType());
            return;
        }
        switch (envelope.eventType()) {
            case EVENT_TYPE_RACE_OPENED -> {
                RaceOpenedData opened = objectMapper.convertValue(payload, RaceOpenedData.class);
                String workflowId = safeString(opened.raceId());
                String message = "Race %s opened for betting".formatted(workflowId);
                scheduleNotification(envelope.eventId(),
                        workflowId,
                        channelSettings.webhookEndpoint(),
                        NotificationChannel.WEBHOOK,
                        message,
                        envelope.occurredAt());
            }
            case EVENT_TYPE_RACE_RESULT_PUBLISHED -> {
                RaceResultPublishedData result = objectMapper.convertValue(payload, RaceResultPublishedData.class);
                String workflowId = safeString(result.raceId());
                String message = "Race %s result published".formatted(workflowId);
                scheduleNotification(envelope.eventId(),
                        workflowId,
                        channelSettings.webhookEndpoint(),
                        NotificationChannel.WEBHOOK,
                        message,
                        envelope.occurredAt());
            }
            case EVENT_TYPE_RACE_RESULT_CORRECTED -> {
                RaceResultCorrectedData corrected = objectMapper.convertValue(payload, RaceResultCorrectedData.class);
                String workflowId = safeString(corrected.raceId());
                String message = "Race %s result corrected".formatted(workflowId);
                scheduleNotification(envelope.eventId(),
                        workflowId,
                        channelSettings.webhookEndpoint(),
                        NotificationChannel.WEBHOOK,
                        message,
                        envelope.occurredAt());
            }
            case EVENT_TYPE_SETTLEMENT_COMPLETED -> {
                SettlementCompletedData settled = objectMapper.convertValue(payload, SettlementCompletedData.class);
                String workflowId = safeString(settled.settlementId());
                String status = safeString(settled.status());
                String poolId = safeString(settled.poolId());
                String payout = settled.totalPayout() == null ? "0" : settled.totalPayout().toPlainString();
                String currency = safeString(settled.currency());
                String message = "Settlement %s completed for pool %s with status %s, payout %s %s"
                        .formatted(workflowId, poolId, status, payout, currency);
                scheduleNotification(envelope.eventId(),
                        workflowId,
                        channelSettings.webhookEndpoint(),
                        NotificationChannel.WEBHOOK,
                        message,
                        envelope.occurredAt());
            }
            case EVENT_TYPE_ROLL_BET_CONTINUED, EVENT_TYPE_ROLL_BET_CONTINUED_LEGACY -> {
                if (EVENT_TYPE_ROLL_BET_CONTINUED_LEGACY.equals(envelope.eventType())) {
                    log.warn("Received legacy eventType {}. Canonical is {}", EVENT_TYPE_ROLL_BET_CONTINUED_LEGACY,
                            EVENT_TYPE_ROLL_BET_CONTINUED);
                }
                String workflowId = resolveWorkflowId(payload);
                String toLeg = safeString(payload.get("toLeg"));
                scheduleNotification(envelope.eventId(),
                        workflowId,
                        channelSettings.emailRecipient(),
                        NotificationChannel.EMAIL,
                        "Roll bet %s continued to leg %s".formatted(workflowId, toLeg),
                        envelope.occurredAt());
            }
            case EVENT_TYPE_ROLL_BET_COMPLETED, EVENT_TYPE_ROLL_BET_COMPLETED_LEGACY -> {
                if (EVENT_TYPE_ROLL_BET_COMPLETED_LEGACY.equals(envelope.eventType())) {
                    log.warn("Received legacy eventType {}. Canonical is {}", EVENT_TYPE_ROLL_BET_COMPLETED_LEGACY,
                            EVENT_TYPE_ROLL_BET_COMPLETED);
                }
                String workflowId = resolveWorkflowId(payload);
                String status = safeString(payload.get("status"));
                String message = "Roll bet %s completed with status %s".formatted(workflowId, status);
                scheduleNotification(envelope.eventId(),
                        workflowId,
                        channelSettings.emailRecipient(),
                        NotificationChannel.EMAIL,
                        message,
                        envelope.occurredAt());
                scheduleNotification(envelope.eventId(),
                        workflowId,
                        channelSettings.smsRecipient(),
                        NotificationChannel.SMS,
                        message,
                        envelope.occurredAt());
                scheduleNotification(envelope.eventId(),
                        workflowId,
                        channelSettings.webhookEndpoint(),
                        NotificationChannel.WEBHOOK,
                        message,
                        envelope.occurredAt());
            }
            default -> log.debug("Ignoring unsupported event type {}", envelope.eventType());
        }
    }

    private void scheduleNotification(String eventId,
                                       String workflowId,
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
        if (!markFirstTrigger(eventId, channel, recipient)) {
            log.debug("Duplicate notification trigger ignored for event {} channel {}", eventId, channel);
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

    private boolean markFirstTrigger(String eventId, NotificationChannel channel, String recipient) {
        String key = eventId + "|" + channel.name() + "|" + recipient;
        synchronized (dedupKeys) {
            if (dedupKeys.containsKey(key)) {
                return false;
            }
            dedupKeys.put(key, Boolean.TRUE);
            return true;
        }
    }

    private String resolveWorkflowId(Map<String, Object> payload) {
        Object value = payload.getOrDefault("rollBetId", payload.get("workflowId"));
        return safeString(value);
    }

    private String safeString(Object value) {
        return value == null ? "" : value.toString();
    }
}
