package com.zero.common.application.messaging;

import com.zero.common.domain.messaging.EventHeaders;
import com.zero.events.common.v1.EventEnvelope;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * Publishes validated event envelopes to Kafka topics.
 */
public class KafkaEventPublisher {

    private final KafkaTemplate<String, byte[]> kafkaTemplate;
    private final ProtobufEnvelopeMapper envelopeMapper;

    public KafkaEventPublisher(KafkaTemplate<String, byte[]> kafkaTemplate,
                               ProtobufEnvelopeMapper envelopeMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.envelopeMapper = envelopeMapper;
    }

    public <T> void publish(String topic, com.zero.common.domain.events.EventEnvelope<T> envelope) {
        publish(topic, envelope, Collections.emptyMap());
    }

    public <T> void publish(String topic,
                            com.zero.common.domain.events.EventEnvelope<T> envelope,
                            Map<String, String> additionalHeaders) {
        Objects.requireNonNull(topic, "topic");
        Objects.requireNonNull(envelope, "envelope");
        EventEnvelope message = Objects.requireNonNull(
                envelopeMapper.toProto(envelope),
                "Mapped protobuf envelope must not be null"
        );

        byte[] payload = message.toByteArray();
        String messageKey = envelope.partitionKey().orElse(envelope.eventId());

        Map<String, String> baseHeaders = EventHeaders.fromEnvelope(envelope);
        Map<String, String> finalHeaders = EventHeaders.merge(baseHeaders, additionalHeaders);

        ProducerRecord<String, byte[]> record = new ProducerRecord<>(
                topic,
                null,
                envelope.producedAt().toEpochMilli(),
                messageKey,
                payload
        );

        finalHeaders.forEach((key, value) -> {
            if (key != null && value != null) {
                record.headers().add(key, value.getBytes(StandardCharsets.UTF_8));
            }
        });

        // Mirror the Kafka record key in headers for downstream consumers that rely on header access only
        record.headers().add("kafka_recordKey", messageKey.getBytes(StandardCharsets.UTF_8));

        kafkaTemplate.send(record);
    }
}
