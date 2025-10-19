package com.zero.wagering.application.support;

import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.application.schema.SchemaRegistryResolver;
import com.zero.common.domain.events.EventEnvelope;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.boot.test.context.TestConfiguration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@TestConfiguration
public class TestKafkaConfig {

    @Bean
    public EnvelopeValidator envelopeValidator() {
        return new EnvelopeValidator();
    }

    @Bean
    public PayloadValidator payloadValidator() {
        SchemaRegistryResolver resolver = new SchemaRegistryResolver();
        return new PayloadValidator(resolver) {
            @Override
            public void validate(String schemaReference, Object payload) {
                // Skip schema validation in tests
            }
        };
    }

    @Bean
    @Primary
    public RecordingKafkaEventPublisher recordingKafkaEventPublisher() {
        return new RecordingKafkaEventPublisher();
    }

    public static class RecordingKafkaEventPublisher extends KafkaEventPublisher {

        private final List<String> topics = new ArrayList<>();
        private final List<EventEnvelope<?>> envelopes = new ArrayList<>();

        public RecordingKafkaEventPublisher() {
            super(null, null);
        }

        @Override
        public <T> void publish(String topic, EventEnvelope<T> envelope) {
            topics.add(topic);
            envelopes.add(envelope);
        }

        public List<String> topics() {
            return Collections.unmodifiableList(topics);
        }

        public List<EventEnvelope<?>> envelopes() {
            return Collections.unmodifiableList(envelopes);
        }

        public void clear() {
            topics.clear();
            envelopes.clear();
        }
    }
}
