package com.zero.common.application.messaging;

import com.zero.common.domain.events.EventEnvelope;

import java.time.Instant;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * Metadata extracted from the shared event envelope.
 */
public record EnvelopeMetadata(String eventId,
                               String eventType,
                               String eventVersion,
                               Instant occurredAt,
                               Instant producedAt,
                               String source,
                               String correlationId,
                               String causationId,
                               String tenantId,
                               String partitionKey,
                               String schemaRef,
                               Map<String, String> metadata) {

    public EnvelopeMetadata {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(eventType, "eventType");
        Objects.requireNonNull(eventVersion, "eventVersion");
        Objects.requireNonNull(occurredAt, "occurredAt");
        producedAt = producedAt == null ? occurredAt : producedAt;
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(correlationId, "correlationId");
        metadata = metadata == null ? Collections.emptyMap() : Collections.unmodifiableMap(metadata);
    }

    public static EnvelopeMetadata from(EventEnvelope<?> envelope) {
        return new EnvelopeMetadata(
                envelope.eventId(),
                envelope.eventType(),
                envelope.eventVersion(),
                envelope.occurredAt(),
                envelope.producedAt(),
                envelope.source(),
                envelope.correlationId(),
                envelope.causationId().orElse(null),
                envelope.tenantId().orElse(null),
                envelope.partitionKey().orElse(null),
                envelope.schemaRef().orElse(null),
                envelope.metadata()
        );
    }

    /**
     * Convenience accessor for OpenTelemetry trace identifiers (stored in metadata if present).
     */
    public String traceId() {
        return metadata.get("traceId");
    }

    /**
     * Convenience accessor for OpenTelemetry span identifiers (stored in metadata if present).
     */
    public String spanId() {
        return metadata.get("spanId");
    }
}
