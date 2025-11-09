package com.zero.wallet.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.protobuf.Message;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.ProtobufEventMapper;
import com.zero.common.dataaccess.outbox.OutboxMessageEntity;
import com.zero.common.dataaccess.outbox.OutboxMessageRepository;
import com.zero.common.dataaccess.outbox.OutboxMessageStatus;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletCreditedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletDebitFailedData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.infrastructure.outbox.OutboxProperties;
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
 * Background publisher that drains wallet outbox rows and publishes to Kafka.
 */
@Component
public class WalletOutboxPublisher {

    private static final Logger LOGGER = LoggerFactory.getLogger(WalletOutboxPublisher.class);

    private final OutboxMessageRepository outboxRepository;
    private final KafkaTemplate<String, byte[]> kafkaTemplate;
    private final ProtobufEventMapper eventMapper;
    private final ObjectMapper objectMapper;
    private final OutboxProperties outboxProperties;
    private final Map<String, Class<?>> eventTypeMapping = new HashMap<>();

    public WalletOutboxPublisher(OutboxMessageRepository outboxRepository,
                                 KafkaTemplate<String, byte[]> kafkaTemplate,
                                 ProtobufEventMapper eventMapper,
                                 ObjectMapper objectMapper,
                                 OutboxProperties outboxProperties) {
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.eventMapper = eventMapper;
        this.objectMapper = objectMapper;
        this.outboxProperties = outboxProperties;
        eventTypeMapping.put("account.wallet.debited.v1", WalletDebitedData.class);
        eventTypeMapping.put("account.wallet.credited.v1", WalletCreditedData.class);
        eventTypeMapping.put("account.wallet.refunded.v1", WalletRefundedData.class);
        eventTypeMapping.put("account.wallet.debit-failed.v1", WalletDebitFailedData.class);
    }

    @Scheduled(fixedDelayString = "${zero.wallet.outbox.poll-interval:PT5S}")
    public void publishPending() {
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
                publish(message);
                outboxRepository.updateStatus(message.getId(), OutboxMessageStatus.PUBLISHED, Instant.now());
            } catch (Exception ex) {
                LOGGER.error("Failed to publish wallet outbox message {}", message.getId(), ex);
                sendToDlq(message, ex);
                outboxRepository.updateStatus(message.getId(), OutboxMessageStatus.FAILED, Instant.now());
            }
        }
    }

    private void publish(OutboxMessageEntity message) throws Exception {
        EventEnvelope<?> envelope = deserialize(message);
        Message protobuf = eventMapper.toMessage(envelope);
        try {
            kafkaTemplate.send(KafkaTopics.WALLET_EVENTS, envelope.eventId(), protobuf.toByteArray()).get();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw interrupted;
        }
    }

    private EventEnvelope<?> deserialize(OutboxMessageEntity message) throws Exception {
        JsonNode root = objectMapper.readTree(message.getPayload());
        String eventType = text(root, "eventType");
        Class<?> payloadType = eventTypeMapping.get(eventType);
        if (payloadType == null) {
            throw new IllegalArgumentException("Unsupported wallet event type " + eventType);
        }
        Object payload = objectMapper.treeToValue(root.get("payload"), payloadType);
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
        String dlqTopic = KafkaTopics.WALLET_EVENTS + ".dlq";
        ProducerRecord<String, byte[]> record = new ProducerRecord<>(
                dlqTopic,
                message.getAggregateId(),
                message.getPayload().getBytes(StandardCharsets.UTF_8)
        );
        record.headers().add(new RecordHeader("x-error", safeBytes(cause.getClass().getName())));
        record.headers().add(new RecordHeader("x-error-message", safeBytes(cause.getMessage())));
        record.headers().add(new RecordHeader("x-event-type", safeBytes(message.getEventType())));
        record.headers().add(new RecordHeader("x-outbox-id", safeBytes(message.getId().toString())));
        try {
            kafkaTemplate.send(record).get();
        } catch (Exception dlqError) {
            LOGGER.error("Failed to publish wallet outbox message {} to DLQ {}", message.getId(), dlqTopic, dlqError);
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
        JsonNode occurredAt = node.get("occurredAt");
        if (occurredAt != null && !occurredAt.isNull()) {
            return occurredAt.asText();
        }
        JsonNode legacy = node.get("timestamp");
        if (legacy != null && !legacy.isNull()) {
            return legacy.asText();
        }
        throw new IllegalArgumentException("Missing field 'occurredAt' (or legacy 'timestamp') in outbox payload");
    }

    private byte[] safeBytes(String value) {
        return value == null ? new byte[0] : value.getBytes(StandardCharsets.UTF_8);
    }
}
