package com.zero.common.application.messaging;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.zero.common.domain.events.EventEnvelope;

import java.io.IOException;

/**
 * Reads canonical JSON event envelopes, including Debezium Connect envelopes that wrap the payload.
 */
public final class JsonEventEnvelopeReader {

    private static final String FIELD_EVENT_TYPE = "eventType";
    private static final String FIELD_PAYLOAD = "payload";
    private static final String FIELD_SCHEMA = "schema";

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
        JsonNode eventType = root.path(FIELD_EVENT_TYPE);
        return eventType.stringValue();
    }

    private JsonNode unwrapConnectEnvelope(JsonNode root) {
        JsonNode candidate = root.path(FIELD_PAYLOAD);
        if (root.has(FIELD_SCHEMA) && candidate.isObject() && candidate.has(FIELD_EVENT_TYPE)) {
            return candidate;
        }
        return root;
    }
}
