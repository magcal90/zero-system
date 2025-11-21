package com.zero.common.application.messaging;

import com.google.protobuf.Message;
import com.google.protobuf.StringValue;
import com.zero.common.domain.events.EventEnvelope;
import org.apache.kafka.clients.producer.MockProducer;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collections;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaEventPublisherTest {

    private MockProducer<String, byte[]> mockProducer;
    private KafkaEventPublisher publisher;

    @BeforeEach
    void setUp() {
        mockProducer = new MockProducer<>(true, new StringSerializer(), new ByteArraySerializer());
        DefaultKafkaProducerFactory<String, byte[]> producerFactory = new DefaultKafkaProducerFactory<>(Collections.emptyMap()) {
            @Override
            protected Producer<String, byte[]> createKafkaProducer() {
                return mockProducer;
            }
        };
        KafkaTemplate<String, byte[]> kafkaTemplate = new KafkaTemplate<>(producerFactory);
        ProtobufEventMapper eventMapper = new ProtobufEventMapper() {
            @Override
            public Message toMessage(EventEnvelope<?> envelope) {
                return StringValue.of("payload");
            }
        };
        ProtobufEnvelopeMapper envelopeMapper = new ProtobufEnvelopeMapper(eventMapper);
        publisher = new KafkaEventPublisher(kafkaTemplate, envelopeMapper);
    }

    @Test
    void publishesWithCanonicalHeaders() {
        Instant occurredAt = Instant.parse("2025-02-02T12:34:56Z");
        EventEnvelope<String> envelope = EventEnvelope.<String>builder(
                        "evt-123",
                        "wallet.credit.requested.v1",
                        "v1",
                        occurredAt,
                        "wallet-service",
                        "{}")
                .correlationId("corr-123")
                .causationId("cause-456")
                .tenantId("ZP")
                .partitionKey("wallet-99")
                .schemaRef("https://schemas.zero-project.io/wallet.credit.requested.v1.json")
                .schemaVersion("1")
                .metadata(Map.of("custom-header", "custom-value"))
                .producedAt(occurredAt.plusMillis(10))
                .build();

        publisher.publish("wallet.events", envelope, Map.of("traceparent", "00-abc-123-01"));

        assertThat(mockProducer.history()).hasSize(1);
        ProducerRecord<String, byte[]> record = mockProducer.history().get(0);

        assertThat(record.topic()).isEqualTo("wallet.events");
        assertThat(record.key()).isEqualTo("wallet-99");
        assertThat(record.headers().lastHeader("message-id")).isNotNull();
        assertThat(asString(record, "message-id")).isEqualTo("evt-123");
        assertThat(asString(record, "message-type")).isEqualTo("wallet.credit.requested.v1");
        assertThat(asString(record, "message-group")).isEqualTo("wallet-service");
        assertThat(asString(record, "x-correlation-id")).isEqualTo("corr-123");
        assertThat(asString(record, "x-causation-id")).isEqualTo("cause-456");
        assertThat(asString(record, "traceparent")).isEqualTo("00-abc-123-01");
        assertThat(asString(record, "custom-header")).isEqualTo("custom-value");
    }

    private static String asString(ProducerRecord<String, byte[]> record, String headerName) {
        return new String(record.headers().lastHeader(headerName).value(), StandardCharsets.UTF_8);
    }
}
