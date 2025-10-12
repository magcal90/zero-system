package com.zero.common.domain.events;

import java.time.Instant;
import java.util.Objects;

/**
 * Canonical event envelope shared across every Kafka topic.
 */
public final class EventEnvelope<T> {

    private final String eventId;
    private final String eventType;
    private final String eventVersion;
    private final Instant timestamp;
    private final String correlationId;
    private final String source;
    private final T payload;

    public EventEnvelope(String eventId,
                         String eventType,
                         String eventVersion,
                         Instant timestamp,
                         String correlationId,
                         String source,
                         T payload) {
        this.eventId = Objects.requireNonNull(eventId, "eventId");
        this.eventType = Objects.requireNonNull(eventType, "eventType");
        this.eventVersion = Objects.requireNonNull(eventVersion, "eventVersion");
        this.timestamp = Objects.requireNonNull(timestamp, "timestamp");
        this.correlationId = Objects.requireNonNull(correlationId, "correlationId");
        this.source = Objects.requireNonNull(source, "source");
        this.payload = Objects.requireNonNull(payload, "payload");
    }

    public String eventId() {
        return eventId;
    }

    public String eventType() {
        return eventType;
    }

    public String eventVersion() {
        return eventVersion;
    }

    public Instant timestamp() {
        return timestamp;
    }

    public String correlationId() {
        return correlationId;
    }

    public String source() {
        return source;
    }

    public T payload() {
        return payload;
    }
}
