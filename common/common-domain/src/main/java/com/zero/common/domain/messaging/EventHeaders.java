package com.zero.common.domain.messaging;

import com.zero.common.domain.events.EventEnvelope;

import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Utility helpers for deriving Kafka headers from the shared {@link EventEnvelope}.
 */
public final class EventHeaders {

    private static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter.ISO_INSTANT;

    private EventHeaders() {
    }

    /**
     * Builds a base, immutable header map for the provided {@link EventEnvelope}.
     */
    public static Map<String, String> fromEnvelope(EventEnvelope<?> envelope) {
        Objects.requireNonNull(envelope, "envelope");
        LinkedHashMap<String, String> headers = new LinkedHashMap<>();
        headers.put(EventHeaderNames.MESSAGE_ID, envelope.eventId());
        headers.put(EventHeaderNames.MESSAGE_TYPE, envelope.eventType());
        headers.put(EventHeaderNames.MESSAGE_VERSION, envelope.eventVersion());
        headers.put(EventHeaderNames.MESSAGE_GROUP, envelope.source());
        headers.put(EventHeaderNames.EVENT_TIMESTAMP, ISO_FORMATTER.format(envelope.occurredAt()));
        headers.put(EventHeaderNames.PRODUCED_AT, ISO_FORMATTER.format(envelope.producedAt()));
        headers.put(EventHeaderNames.CORRELATION_ID, envelope.correlationId());
        envelope.causationId().ifPresent(value -> headers.put(EventHeaderNames.CAUSATION_ID, value));
        envelope.tenantId().ifPresent(value -> headers.put(EventHeaderNames.TENANT_ID, value));
        envelope.partitionKey().ifPresent(value -> headers.put(EventHeaderNames.PARTITION_KEY, value));
        envelope.schemaRef().ifPresent(value -> {
            if (!value.isBlank()) {
                headers.put(EventHeaderNames.SCHEMA_REF, value);
            }
        });
        envelope.schemaVersion().ifPresent(value -> {
            if (!value.isBlank()) {
                headers.put(EventHeaderNames.SCHEMA_VERSION, value);
            }
        });
        if (!envelope.metadata().isEmpty()) {
            envelope.metadata().forEach((key, value) -> headers.putIfAbsent(key, value));
        }
        return Collections.unmodifiableMap(headers);
    }

    /**
     * Returns a new immutable map with trace context headers merged in.
     */
    public static Map<String, String> withTraceparent(Map<String, String> headers,
                                                      String traceparent,
                                                      String tracestate) {
        Objects.requireNonNull(headers, "headers");
        LinkedHashMap<String, String> merged = new LinkedHashMap<>(headers);
        if (traceparent != null && !traceparent.isBlank()) {
            merged.put(EventHeaderNames.TRACE_PARENT, traceparent);
        }
        if (tracestate != null && !tracestate.isBlank()) {
            merged.put(EventHeaderNames.TRACE_STATE, tracestate);
        }
        return Collections.unmodifiableMap(merged);
    }

    /**
     * Returns a new immutable map with additional custom headers applied.
     */
    public static Map<String, String> merge(Map<String, String> headers,
                                            Map<String, String> additional) {
        Objects.requireNonNull(headers, "headers");
        if (additional == null || additional.isEmpty()) {
            return headers;
        }
        LinkedHashMap<String, String> merged = new LinkedHashMap<>(headers);
        additional.forEach((key, value) -> {
            if (key != null && value != null) {
                merged.put(key, value);
            }
        });
        return Collections.unmodifiableMap(merged);
    }
}
