package com.zero.infrastructure.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.domain.events.EventEnvelope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Default JSON serializer for outbox payloads.
 */
final class JacksonOutboxEventSerializer implements OutboxEventSerializer {

    private static final Logger LOGGER = LoggerFactory.getLogger(JacksonOutboxEventSerializer.class);

    private final ObjectMapper objectMapper;

    JacksonOutboxEventSerializer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public String serialize(EventEnvelope<?> envelope) {
        try {
            return objectMapper.writeValueAsString(envelope);
        } catch (JsonProcessingException ex) {
            LOGGER.error("Failed to serialise event {} for outbox", envelope.eventType(), ex);
            throw new IllegalStateException("Unable to serialise envelope for outbox", ex);
        }
    }
}
