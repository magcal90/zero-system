package com.zero.orchestrator.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.domain.events.settlement.LegSettlementOutcome;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Consumes {@code leg.settled} events and routes them to the roll bet processor so the
 * orchestrator can continue the workflow on the next leg.
 */
@Component
class RollBetListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(RollBetListener.class);

    private final ObjectMapper objectMapper;
    private final RollBetProcessor processor;

    RollBetListener(ObjectMapper objectMapper, RollBetProcessor processor) {
        this.objectMapper = objectMapper;
        this.processor = processor;
    }

    @KafkaListener(topics = "leg.settled", groupId = "orchestrator-rollbet")
    public void onMessage(@Payload String message, ConsumerRecord<String, String> record) {
        try {
            EventEnvelope envelope = objectMapper.readValue(message, EventEnvelope.class);
            if (!"leg.settled".equalsIgnoreCase(envelope.eventType())) {
                LOGGER.debug("Ignoring event {} on topic {}", envelope.eventType(), record.topic());
                return;
            }
            handleEvent(envelope.payload(), envelope.occurredAt());
        } catch (JsonProcessingException ex) {
            LOGGER.error("Failed to parse leg.settled event from {}: {}", record.topic(), ex.getMessage(), ex);
        } catch (Exception ex) {
            LOGGER.error("Failed to process leg.settled event from {}: {}", record.topic(), ex.getMessage(), ex);
        }
    }

    @SuppressWarnings("unchecked")
    private void handleEvent(Map<String, Object> payload, Instant occurredAt) {
        UUID workflowId = uuid(payload.get("workflowId"));
        UUID betId = uuid(payload.get("betId"));
        int legNumber = integer(payload.getOrDefault("legNumber", payload.get("leg")));
        LegSettlementOutcome outcome = outcome(payload.get("outcome"));
        boolean finalLeg = bool(payload.get("finalLeg"));
        processor.handleLegSettled(workflowId, betId, legNumber, outcome, finalLeg, occurredAt);
    }

    private UUID uuid(Object value) {
        if (value instanceof UUID uuid) {
            return uuid;
        }
        if (value instanceof String str && StringUtils.hasText(str)) {
            return UUID.fromString(str.trim());
        }
        throw new IllegalArgumentException("Value %s cannot be converted to UUID".formatted(value));
    }

    private int integer(Object value) {
        if (value instanceof Number number) {
            return Math.max(1, number.intValue());
        }
        if (value instanceof String str && StringUtils.hasText(str)) {
            try {
                return Math.max(1, Integer.parseInt(str.trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        return 1;
    }

    private boolean bool(Object value) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof String str && StringUtils.hasText(str)) {
            return Boolean.parseBoolean(str.trim());
        }
        if (value instanceof Number number) {
            return number.intValue() != 0;
        }
        return false;
    }

    private LegSettlementOutcome outcome(Object value) {
        if (value instanceof LegSettlementOutcome outcome) {
            return outcome;
        }
        if (value instanceof String str && StringUtils.hasText(str)) {
            String normalized = str.trim().toUpperCase();
            if (normalized.startsWith("LEG_OUTCOME_")) {
                normalized = normalized.substring("LEG_OUTCOME_".length());
            }
            try {
                return LegSettlementOutcome.valueOf(normalized);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return LegSettlementOutcome.WIN;
    }
}
