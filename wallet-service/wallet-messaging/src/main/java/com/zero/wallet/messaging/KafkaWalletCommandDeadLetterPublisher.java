package com.zero.wallet.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * Kafka-backed publisher that forwards unprocessable wallet commands to a dedicated DLQ topic.
 */
@Component
public class KafkaWalletCommandDeadLetterPublisher implements WalletCommandDeadLetterPublisher {

    private static final Logger LOGGER = LoggerFactory.getLogger(KafkaWalletCommandDeadLetterPublisher.class);

    private final KafkaTemplate<String, byte[]> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public KafkaWalletCommandDeadLetterPublisher(KafkaTemplate<String, byte[]> kafkaTemplate,
                                                 ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publish(EventEnvelope<?> envelope,
                        String errorReason,
                        String idempotencyKey,
                        Throwable cause) {
        try {
            byte[] payload = objectMapper.writeValueAsBytes(envelope);
            ProducerRecord<String, byte[]> record = new ProducerRecord<>(
                    KafkaTopics.WALLET_COMMAND_DLQ,
                    envelope.eventId(),
                    payload
            );
            record.headers().add(new RecordHeader("x-error", safeBytes(errorReason)));
            record.headers().add(new RecordHeader("x-retries", "0".getBytes(StandardCharsets.UTF_8)));
            if (idempotencyKey != null && !idempotencyKey.isBlank()) {
                record.headers().add(new RecordHeader("x-idempotency-key", idempotencyKey.getBytes(StandardCharsets.UTF_8)));
            }
            if (cause != null) {
                record.headers().add(new RecordHeader("x-exception-type", cause.getClass().getName().getBytes(StandardCharsets.UTF_8)));
                String message = cause.getMessage() == null ? "" : cause.getMessage();
                record.headers().add(new RecordHeader("x-exception-message", message.getBytes(StandardCharsets.UTF_8)));
            }
            kafkaTemplate.send(record);
        } catch (JsonProcessingException serializationError) {
            LOGGER.error("Failed to serialize wallet command {} for DLQ", envelope.eventId(), serializationError);
        } catch (Exception kafkaError) {
            LOGGER.error("Failed to publish wallet command {} to DLQ", envelope.eventId(), kafkaError);
        }
    }

    private byte[] safeBytes(String value) {
        return value == null ? "UNKNOWN".getBytes(StandardCharsets.UTF_8) : value.getBytes(StandardCharsets.UTF_8);
    }
}
