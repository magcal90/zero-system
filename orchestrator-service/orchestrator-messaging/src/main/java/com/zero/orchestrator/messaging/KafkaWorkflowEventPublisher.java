package com.zero.orchestrator.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.orchestrator.application.port.out.WorkflowEventPublisher;
import com.zero.orchestrator.domain.event.RollBetContinuedEvent;
import com.zero.orchestrator.domain.event.WorkflowCompletedEvent;
import com.zero.orchestrator.domain.event.WorkflowDomainEvent;
import com.zero.orchestrator.domain.event.WorkflowFailedEvent;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class KafkaWorkflowEventPublisher implements WorkflowEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaWorkflowEventPublisher.class);
    private static final String SOURCE_SERVICE = "orchestrator-service";
    private static final String EVENT_TYPE_ROLL_BET_CONTINUED = "roll-bet.continued.v1";
    private static final String EVENT_TYPE_ROLL_BET_COMPLETED = "roll-bet.completed.v1";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public KafkaWorkflowEventPublisher(KafkaTemplate<String, String> kafkaTemplate,
                                       ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publishAll(List<WorkflowDomainEvent> events) {
        for (WorkflowDomainEvent event : events) {
            OutboundMessage message = mapEvent(event);
            if (message == null) {
                continue;
            }
            try {
                String payload = objectMapper.writeValueAsString(message.envelope());
                kafkaTemplate.send(new ProducerRecord<>(message.topic(), message.key(), payload));
                log.debug("Published {} to {}", event.getClass().getSimpleName(), message.topic());
            } catch (JsonProcessingException e) {
                log.error("Failed to serialize event {}", event, e);
            }
        }
    }

    private OutboundMessage mapEvent(WorkflowDomainEvent event) {
        if (event instanceof RollBetContinuedEvent roll) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("rollBetId", roll.workflowId());
            payload.put("fromLeg", roll.fromLeg());
            payload.put("toLeg", roll.toLeg());
            payload.put("stake", money(roll.stakeAmount(), roll.currency()));
            payload.put("accountId", roll.accountId());
            payload.put("channel", roll.channel());
            payload.put("currency", roll.currency());
            payload.put("poolId", roll.nextPoolId());
            payload.put("selectionFormat", roll.selectionFormat());
            payload.put("placeMasks", roll.placeMasks());
            payload.put("lineCount", roll.lineCount());
            payload.put("totalLegs", roll.totalLegs());
            return new OutboundMessage(
                    KafkaTopics.ORCHESTRATOR_EVENTS,
                    roll.workflowId().toString(),
                    envelope(EVENT_TYPE_ROLL_BET_CONTINUED, roll.eventId().toString(), roll.workflowId().toString(), roll.occurredAt(), payload)
            );
        }
        if (event instanceof WorkflowCompletedEvent completed) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("rollBetId", completed.workflowId());
            payload.put("status", toFinalStatus(completed.finalStatus()));
            payload.put("finalPayout", money(completed.finalPayoutAmount(), completed.currency()));
            return new OutboundMessage(
                    KafkaTopics.ORCHESTRATOR_EVENTS,
                    completed.workflowId().toString(),
                    envelope(EVENT_TYPE_ROLL_BET_COMPLETED, completed.eventId().toString(), completed.workflowId().toString(), completed.occurredAt(), payload)
            );
        }
        if (event instanceof WorkflowFailedEvent failed) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("rollBetId", failed.workflowId());
            payload.put("status", "ROLL_BET_FINAL_STATUS_LOST");
            payload.put("finalPayout", money(BigDecimal.ZERO, "SGD"));
            payload.put("reason", failed.reason());
            return new OutboundMessage(
                    KafkaTopics.ORCHESTRATOR_EVENTS,
                    failed.workflowId().toString(),
                    envelope(EVENT_TYPE_ROLL_BET_COMPLETED, failed.eventId().toString(), failed.workflowId().toString(), failed.occurredAt(), payload)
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

    private String toFinalStatus(String finalStatus) {
        return "WON".equals(finalStatus)
                ? "ROLL_BET_FINAL_STATUS_WON"
                : "ROLL_BET_FINAL_STATUS_LOST";
    }

    private Map<String, Object> money(BigDecimal amount, String currency) {
        BigDecimal safeAmount = amount == null ? BigDecimal.ZERO : amount.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        BigDecimal[] unitsAndFraction = safeAmount.divideAndRemainder(BigDecimal.ONE);
        long units = unitsAndFraction[0].longValue();
        int nanos = unitsAndFraction[1].movePointRight(9).intValue();
        Map<String, Object> money = new HashMap<>();
        money.put("units", units);
        money.put("nanos", nanos);
        money.put("currencyCode", currency == null || currency.isBlank() ? "SGD" : currency);
        return money;
    }

    private record OutboundMessage(String topic, String key, EventEnvelope<Map<String, Object>> envelope) {
    }
}
