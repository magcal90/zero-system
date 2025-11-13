package com.zero.pool.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.application.messaging.ProtobufEventMapper;
import com.zero.common.dataaccess.outbox.OutboxMessageEntity;
import com.zero.common.dataaccess.outbox.OutboxMessageRepository;
import com.zero.common.dataaccess.outbox.OutboxMessageStatus;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.pool.PoolRegisterAcceptedData;
import com.zero.common.domain.events.pool.PoolRegisterRejectedData;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.pool.PoolTotalsUpdatedData;
import com.zero.common.domain.events.pool.PoolUpdatedData;
import com.zero.infrastructure.outbox.OutboxProperties;
import com.google.protobuf.Message;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Background publisher that drains the pool outbox table and forwards events to Kafka topics.
 */
@Component
public class PoolOutboxPublisher {

    private static final Logger LOGGER = LoggerFactory.getLogger(PoolOutboxPublisher.class);

    private final OutboxMessageRepository outboxRepository;
    private final KafkaTemplate<String, byte[]> kafkaTemplate;
    private final ProtobufEventMapper eventMapper;
    private final ObjectMapper objectMapper;
    private final OutboxProperties outboxProperties;

    private final Map<String, Class<?>> payloadTypeByEvent = new HashMap<>();

    public PoolOutboxPublisher(OutboxMessageRepository outboxRepository,
                               KafkaTemplate<String, byte[]> kafkaTemplate,
                               ProtobufEventMapper eventMapper,
                               ObjectMapper objectMapper,
                               OutboxProperties outboxProperties) {
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.eventMapper = eventMapper;
        this.objectMapper = objectMapper;
        this.outboxProperties = outboxProperties;
        payloadTypeByEvent.put("pool.updated.v1", PoolUpdatedData.class);
        payloadTypeByEvent.put("pool.snapshot.v1", PoolSnapshotData.class);
        payloadTypeByEvent.put("pool.register.accepted.v1", PoolRegisterAcceptedData.class);
        payloadTypeByEvent.put("pool.register.rejected.v1", PoolRegisterRejectedData.class);
        payloadTypeByEvent.put("pool.totals.updated.v1", PoolTotalsUpdatedData.class);
        payloadTypeByEvent.put("betting.bet.registered.v1", BetRegisteredData.class);
        payloadTypeByEvent.put("betting.bet.rejected.v1", BetRejectedData.class);
    }

    @Scheduled(fixedDelayString = "${zero.outbox.poll-interval:PT5S}")
    public void publishPendingMessages() {
        if (!outboxProperties.isEnabled()) {
            return;
        }
        List<OutboxMessageEntity> messages = outboxRepository.findTop100ByStatusOrderByCreatedAtAsc(OutboxMessageStatus.NEW);
        if (messages.isEmpty()) {
            return;
        }
        int batchSize = Math.max(1, outboxProperties.getBatchSize());
        int processed = 0;
        for (OutboxMessageEntity message : messages) {
            if (processed >= batchSize) {
                break;
            }
            processed++;
            try {
                publishMessage(message);
                outboxRepository.updateStatus(message.getId(), OutboxMessageStatus.PUBLISHED, Instant.now());
            } catch (Exception ex) {
                LOGGER.error("Failed to publish pool outbox message {}", message.getId(), ex);
                sendToDlq(message, ex);
                outboxRepository.updateStatus(message.getId(), OutboxMessageStatus.FAILED, Instant.now());
            }
        }
    }

    private void publishMessage(OutboxMessageEntity message) throws Exception {
        EventEnvelope<?> envelope = deserialize(message);
        String topic = message.getAggregateType();
        Message protobuf = eventMapper.toMessage(envelope);
        try {
            kafkaTemplate.send(topic, envelope.eventId(), protobuf.toByteArray()).get();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw ex;
        }
    }

    private EventEnvelope<?> deserialize(OutboxMessageEntity message) throws Exception {
        JsonNode root = objectMapper.readTree(message.getPayload());
        String eventType = text(root, "eventType");
        Class<?> payloadClass = payloadTypeByEvent.get(eventType);
        if (payloadClass == null) {
            throw new IllegalArgumentException("Unsupported pool event type: " + eventType);
        }
        Object payload = objectMapper.treeToValue(root.get("payload"), payloadClass);
        return new EventEnvelope<>(
                text(root, "eventId"),
                eventType,
                text(root, "eventVersion"),
                Instant.parse(timestamp(root)),
                text(root, "correlationId"),
                text(root, "source"),
                payload
        );
    }

    private void sendToDlq(OutboxMessageEntity message, Throwable cause) {
        String dlqTopic = message.getAggregateType() + ".dlq";
        ProducerRecord<String, byte[]> record = new ProducerRecord<>(
                dlqTopic,
                message.getAggregateId(),
                message.getPayload().getBytes(StandardCharsets.UTF_8)
        );
        record.headers().add(new RecordHeader("x-error", cause.getClass().getName().getBytes(StandardCharsets.UTF_8)));
        String errorMessage = cause.getMessage() == null ? "" : cause.getMessage();
        record.headers().add(new RecordHeader("x-error-message", errorMessage.getBytes(StandardCharsets.UTF_8)));
        record.headers().add(new RecordHeader("x-event-type", message.getEventType().getBytes(StandardCharsets.UTF_8)));
        record.headers().add(new RecordHeader("x-outbox-id", message.getId().toString().getBytes(StandardCharsets.UTF_8)));
        try {
            kafkaTemplate.send(record).get();
        } catch (Exception dlqError) {
            LOGGER.error("Failed to publish pool outbox message {} to DLQ {}", message.getId(), dlqTopic, dlqError);
        }
    }

    private String text(JsonNode node, String fieldName) {
        JsonNode child = node.get(fieldName);
        if (child == null || child.isNull()) {
            throw new IllegalArgumentException("Missing field '%s' in outbox payload".formatted(fieldName));
        }
        return child.asText();
    }

    private String timestamp(JsonNode node) {
        JsonNode primary = node.get("occurredAt");
        if (primary != null && !primary.isNull()) {
            return primary.asText();
        }
        JsonNode legacy = node.get("timestamp");
        if (legacy != null && !legacy.isNull()) {
            return legacy.asText();
        }
        throw new IllegalArgumentException("Missing field 'occurredAt' (or legacy 'timestamp') in outbox payload");
    }
}
