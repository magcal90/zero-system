package com.zero.event.domain.event;

import com.zero.event.domain.model.LifecycleMetadata;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record PoolCancelledEvent(UUID eventId,
                                 UUID raceId,
                                 UUID poolId,
                                 String poolCode,
                                 String reason,
                                 Instant occurredAt,
                                 LifecycleMetadata metadata) implements PoolDomainEvent {

    public PoolCancelledEvent {
        Objects.requireNonNull(eventId, "eventId must not be null");
        Objects.requireNonNull(raceId, "raceId must not be null");
        Objects.requireNonNull(poolId, "poolId must not be null");
        Objects.requireNonNull(poolCode, "poolCode must not be null");
        reason = normalise(reason);
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        Objects.requireNonNull(metadata, "metadata must not be null");
    }

    private static String normalise(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
