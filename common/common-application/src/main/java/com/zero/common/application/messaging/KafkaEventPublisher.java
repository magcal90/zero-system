package com.zero.common.application.messaging;

import java.util.Objects;

import com.google.protobuf.Message;
import com.zero.common.domain.events.EventEnvelope;
import org.springframework.kafka.core.KafkaTemplate;

/**
 * Publishes validated event envelopes to Kafka topics.
 */
public class KafkaEventPublisher {

    private final KafkaTemplate<String, byte[]> kafkaTemplate;
    private final ProtobufEventMapper eventMapper;

    public KafkaEventPublisher(KafkaTemplate<String, byte[]> kafkaTemplate,
                               ProtobufEventMapper eventMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.eventMapper = eventMapper;
    }

    public <T> void publish(String topic, EventEnvelope<T> envelope) {
        Message message = Objects.requireNonNull(eventMapper.toMessage(envelope), "Mapped protobuf message must not be null");
        kafkaTemplate.send(topic, envelope.eventId(), message.toByteArray());
    }
}
