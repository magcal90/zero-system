package com.zero.orchestrator.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JavaType;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.orchestrator.application.port.in.command.StartWorkflowCommand;
import com.zero.orchestrator.application.service.WorkflowService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Component
public class KafkaWorkflowListener {

    private static final Logger log = LoggerFactory.getLogger(KafkaWorkflowListener.class);
    private static final String EVENT_TYPE_ROLL_BET_PLACED = "roll-bet.placed.v1";
    private static final String EVENT_TYPE_ROLL_BET_PLACED_LEGACY = "roll-bet-placed";
    private static final String SOURCE_TOPIC = KafkaTopics.WAGERING_EVENTS;

    private final ObjectMapper objectMapper;
    private final WorkflowService workflowService;

    public KafkaWorkflowListener(ObjectMapper objectMapper,
                                 WorkflowService workflowService) {
        this.objectMapper = objectMapper;
        this.workflowService = workflowService;
    }

    @KafkaListener(topics = SOURCE_TOPIC, groupId = "orchestrator-service")
    public void consume(@Payload String message, ConsumerRecord<String, String> record) {
        try {
            EventEnvelope<Map<String, Object>> envelope = readEnvelope(message);
            validateEnvelope(envelope, record.topic());
            if (!supportsRollBetPlaced(envelope.eventType())) {
                log.debug("Ignoring event type {} on topic {}", envelope.eventType(), record.topic());
                return;
            }
            if (EVENT_TYPE_ROLL_BET_PLACED_LEGACY.equals(envelope.eventType())) {
                log.warn("Received legacy eventType {}. Canonical is {}", EVENT_TYPE_ROLL_BET_PLACED_LEGACY,
                        EVENT_TYPE_ROLL_BET_PLACED);
            }
            handleRollBetPlaced(envelope.payload(), envelope.occurredAt());
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize orchestrator event from {}: {}", record.topic(), e.getMessage(), e);
        } catch (Exception e) {
            log.error("Failed to process orchestrator event: {}", e.getMessage(), e);
        }
    }

    private EventEnvelope<Map<String, Object>> readEnvelope(String message) throws JsonProcessingException {
        JavaType envelopeType = objectMapper.getTypeFactory()
                .constructParametricType(EventEnvelope.class, Map.class);
        return objectMapper.readValue(message, envelopeType);
    }

    private void validateEnvelope(EventEnvelope<Map<String, Object>> envelope, String topic) {
        requireNonBlank(envelope.eventId(), "eventId");
        requireNonBlank(envelope.eventType(), "eventType");
        requireNonBlank(envelope.eventVersion(), "eventVersion");
        requireNonBlank(envelope.source(), "source");
        requireNonBlank(envelope.correlationId(), "correlationId");
        Objects.requireNonNull(envelope.occurredAt(), "occurredAt must not be null");
        Objects.requireNonNull(envelope.producedAt(), "producedAt must not be null");
        Objects.requireNonNull(envelope.payload(), "payload must not be null");
        if (!"v1".equals(envelope.eventVersion())) {
            throw new IllegalArgumentException("Unsupported roll-bet envelope version: " + envelope.eventVersion());
        }
        if (!SOURCE_TOPIC.equals(topic)) {
            throw new IllegalArgumentException("Unexpected topic for roll-bet envelope: " + topic);
        }
    }

    private void requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
    }

    private boolean supportsRollBetPlaced(String eventType) {
        return EVENT_TYPE_ROLL_BET_PLACED.equals(eventType)
                || EVENT_TYPE_ROLL_BET_PLACED_LEGACY.equals(eventType);
    }

    private void handleRollBetPlaced(Map<String, Object> payload, Instant occurredAt) {
        UUID workflowId = requiredUuid(payload, "rollBetId", "roll_bet_id");
        UUID betId = requiredUuid(payload, "betId", "bet_id");
        int totalLegs = legCount(payload.get("legs"), payload.get("totalLegs"));
        BigDecimal initialStake = money(payload.getOrDefault("initialStake", payload.get("initial_stake")));
        String currency = currency(payload.getOrDefault("initialStake", payload.get("initial_stake")));
        StartWorkflowCommand command = new StartWorkflowCommand(
                workflowId,
                betId,
                totalLegs,
                occurredAt,
                initialStake,
                currency
        );
        workflowService.startWorkflow(command);
    }

    private UUID requiredUuid(Map<String, Object> payload, String... keys) {
        for (String key : keys) {
            Object value = payload.get(key);
            if (value != null) {
                return uuid(value);
            }
        }
        throw new IllegalArgumentException("Missing UUID value for keys " + String.join(", ", keys));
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

    private int legCount(Object legsValue, Object totalLegsValue) {
        if (legsValue instanceof List<?> list && !list.isEmpty()) {
            return list.size();
        }
        if (totalLegsValue instanceof Number number && number.intValue() > 0) {
            return number.intValue();
        }
        if (totalLegsValue instanceof String str && !str.isBlank()) {
            return Math.max(1, Integer.parseInt(str));
        }
        throw new IllegalArgumentException("roll-bet-placed payload must include legs or totalLegs");
    }

    private BigDecimal money(Object value) {
        if (value instanceof Number number) {
            return new BigDecimal(number.toString());
        }
        if (value instanceof Map<?, ?> map) {
            Object units = map.get("units");
            Object nanos = map.get("nanos");
            if (units instanceof Number unitNumber) {
                BigDecimal amount = BigDecimal.valueOf(unitNumber.longValue());
                if (nanos instanceof Number nanosNumber) {
                    amount = amount.add(BigDecimal.valueOf(nanosNumber.longValue(), 9));
                }
                return amount;
            }
        }
        return BigDecimal.ZERO;
    }

    private String currency(Object value) {
        if (value instanceof Map<?, ?> map) {
            Object currencyCode = map.get("currencyCode");
            if (currencyCode == null) {
                currencyCode = map.get("currency_code");
            }
            if (currencyCode instanceof String code && !code.isBlank()) {
                return code;
            }
        }
        return "SGD";
    }
}
