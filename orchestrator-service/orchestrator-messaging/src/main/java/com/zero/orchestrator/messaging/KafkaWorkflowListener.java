package com.zero.orchestrator.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.domain.events.settlement.LegSettlementOutcome;
import com.zero.orchestrator.application.port.in.command.FailWorkflowCommand;
import com.zero.orchestrator.application.port.in.command.LegSettledCommand;
import com.zero.orchestrator.application.port.in.command.StartWorkflowCommand;
import com.zero.orchestrator.application.service.WorkflowService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Component
public class KafkaWorkflowListener {

    private static final Logger log = LoggerFactory.getLogger(KafkaWorkflowListener.class);

    private final ObjectMapper objectMapper;
    private final WorkflowService workflowService;

    public KafkaWorkflowListener(ObjectMapper objectMapper,
                                 WorkflowService workflowService) {
        this.objectMapper = objectMapper;
        this.workflowService = workflowService;
    }

    @KafkaListener(topics = {"leg.settled", "workflow.start", "workflow.fail"}, groupId = "orchestrator-service")
    public void consume(@Payload String message, ConsumerRecord<String, String> record) {
        try {
            EventEnvelope envelope = objectMapper.readValue(message, EventEnvelope.class);
            dispatch(envelope);
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize orchestrator event from {}: {}", record.topic(), e.getMessage(), e);
        } catch (Exception e) {
            log.error("Failed to process orchestrator event: {}", e.getMessage(), e);
        }
    }

    private void dispatch(EventEnvelope envelope) {
        Map<String, Object> payload = envelope.payload();
        switch (envelope.eventType()) {
            case "workflow.start" -> handleWorkflowStart(payload, envelope.occurredAt());
            case "leg.settled" -> handleLegSettled(payload, envelope.occurredAt());
            case "workflow.fail" -> handleWorkflowFail(payload, envelope.occurredAt());
            default -> log.debug("No handler for event type {}", envelope.eventType());
        }
    }

    private void handleWorkflowStart(Map<String, Object> payload, Instant occurredAt) {
        StartWorkflowCommand command = new StartWorkflowCommand(
                uuid(payload.get("workflowId")),
                uuid(payload.get("betId")),
                integer(payload.getOrDefault("totalLegs", 1)),
                occurredAt
        );
        workflowService.startWorkflow(command);
    }

    private void handleLegSettled(Map<String, Object> payload, Instant occurredAt) {
        LegSettledCommand command = new LegSettledCommand(
                uuid(payload.get("workflowId")),
                uuid(payload.get("betId")),
                integer(payload.getOrDefault("legNumber", payload.getOrDefault("leg", 1))),
                outcome(payload.get("outcome")),
                bool(payload.get("finalLeg")),
                occurredAt
        );
        workflowService.recordLegSettled(command);
    }

    private void handleWorkflowFail(Map<String, Object> payload, Instant occurredAt) {
        FailWorkflowCommand command = new FailWorkflowCommand(
                uuid(payload.get("workflowId")),
                string(payload.get("reason")),
                occurredAt
        );
        workflowService.failWorkflow(command);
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

    private int integer(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String str && !str.isBlank()) {
            return Integer.parseInt(str);
        }
        return 1;
    }

    private String string(Object value) {
        return value == null ? "" : value.toString();
    }

    private boolean bool(Object value) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof String str && !str.isBlank()) {
            return Boolean.parseBoolean(str);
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
        if (value instanceof String str && !str.isBlank()) {
            String normalised = str.trim().toUpperCase();
            if (normalised.startsWith("LEG_OUTCOME_")) {
                normalised = normalised.substring("LEG_OUTCOME_".length());
            }
            try {
                return LegSettlementOutcome.valueOf(normalised);
            } catch (IllegalArgumentException ignored) {
                return LegSettlementOutcome.WIN;
            }
        }
        return LegSettlementOutcome.WIN;
    }
}
