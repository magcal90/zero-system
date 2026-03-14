package com.zero.common.application.messaging;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.domain.events.EventEnvelope;

import java.io.IOException;

/**
 * Reads canonical JSON event envelopes, including Debezium Connect envelopes that wrap the payload.
 */
public final class JsonEventEnvelopeReader {

    private final ObjectMapper objectMapper;

    public JsonEventEnvelopeReader(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public boolean looksLikeJson(byte[] payload) {
        for (byte value : payload) {
            if (!Character.isWhitespace(value)) {
                return value == '{';
            }
        }
        return false;
    }

    public <T> EventEnvelope<T> fromJson(byte[] payload, Class<T> targetType) throws IOException {
        JsonNode root = unwrapConnectEnvelope(objectMapper.readTree(payload));
        JavaType envelopeType = objectMapper.getTypeFactory()
                .constructParametricType(EventEnvelope.class, targetType);
        return objectMapper.readerFor(envelopeType).readValue(root);
    }

    public <T> T fromJson(byte[] payload, TypeReference<T> targetType) throws IOException {
        JsonNode root = unwrapConnectEnvelope(objectMapper.readTree(payload));
        return objectMapper.readerFor(targetType).readValue(root);
    }

    public String eventType(byte[] payload) throws IOException {
        JsonNode root = unwrapConnectEnvelope(objectMapper.readTree(payload));
        JsonNode eventType = root.path("eventType");
        return eventType.isTextual() ? eventType.asText() : null;
    }

    private JsonNode unwrapConnectEnvelope(JsonNode root) {
        JsonNode candidate = root.path("payload");
        if (root.has("schema") && candidate.isObject() && candidate.has("eventType")) {
            return candidate;
        }
        return root;
    }
}
