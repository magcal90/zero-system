package com.zero.common.application.outbox;

import com.zero.common.application.messaging.EnvelopeMetadata;
import com.zero.common.domain.events.EventEnvelope;

import java.util.Objects;
import java.util.function.Function;

/**
 * Canonical representation of an outbox entry (metadata + serialized payload).
 * Services can persist this descriptor to their transactional outbox tables.
 */
public record OutboxMessageDescriptor(String aggregateType,
                                      String aggregateId,
                                      EnvelopeMetadata metadata,
                                      String payload) {

    public OutboxMessageDescriptor {
        Objects.requireNonNull(aggregateType, "aggregateType");
        Objects.requireNonNull(aggregateId, "aggregateId");
        Objects.requireNonNull(metadata, "metadata");
        Objects.requireNonNull(payload, "payload");
        if (aggregateType.isBlank()) {
            throw new IllegalArgumentException("aggregateType must not be blank");
        }
        if (aggregateId.isBlank()) {
            throw new IllegalArgumentException("aggregateId must not be blank");
        }
    }

    public static OutboxMessageDescriptor from(String aggregateType,
                                               String aggregateId,
                                               EventEnvelope<?> envelope,
                                               Function<EventEnvelope<?>, String> serializer) {
        Objects.requireNonNull(envelope, "envelope");
        Objects.requireNonNull(serializer, "serializer");
        String payload = serializer.apply(envelope);
        if (payload == null || payload.isBlank()) {
            throw new IllegalArgumentException("Serialized payload must not be blank");
        }
        return new OutboxMessageDescriptor(
                aggregateType,
                aggregateId,
                EnvelopeMetadata.from(envelope),
                payload
        );
    }
}
