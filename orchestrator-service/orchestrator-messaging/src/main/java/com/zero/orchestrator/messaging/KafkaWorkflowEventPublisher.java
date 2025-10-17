package com.zero.orchestrator.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class KafkaWorkflowEventPublisher implements WorkflowEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaWorkflowEventPublisher.class);
    private static final String SOURCE_SERVICE = "orchestrator-service";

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
            payload.put("workflowId", roll.workflowId());
            payload.put("betId", roll.betId());
            payload.put("legNumber", roll.nextLegNumber());
            return new OutboundMessage(
                    "rollbet.continued",
                    roll.betId().toString(),
                    envelope("rollbet.continued", roll.eventId(), roll.occurredAt(), payload)
            );
        }
        if (event instanceof WorkflowCompletedEvent completed) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("workflowId", completed.workflowId());
            payload.put("betId", completed.betId());
            return new OutboundMessage(
                    "workflow.completed",
                    completed.workflowId().toString(),
                    envelope("workflow.completed", completed.eventId(), completed.occurredAt(), payload)
            );
        }
        if (event instanceof WorkflowFailedEvent failed) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("workflowId", failed.workflowId());
            payload.put("reason", failed.reason());
            return new OutboundMessage(
                    "workflow.failed",
                    failed.workflowId().toString(),
                    envelope("workflow.failed", failed.eventId(), failed.occurredAt(), payload)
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
