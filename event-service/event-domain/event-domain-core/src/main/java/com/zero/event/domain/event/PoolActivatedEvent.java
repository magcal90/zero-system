package com.zero.event.domain.event;

import com.zero.event.domain.model.LifecycleMetadata;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record PoolActivatedEvent(UUID eventId,
                                 UUID raceId,
                                 UUID poolId,
                                 String poolCode,
                                 Instant occurredAt,
                                 LifecycleMetadata metadata) implements PoolDomainEvent {

    public PoolActivatedEvent {
        eventId = Objects.requireNonNull(eventId, "eventId must not be null");
        raceId = Objects.requireNonNull(raceId, "raceId must not be null");
        poolId = Objects.requireNonNull(poolId, "poolId must not be null");
        poolCode = Objects.requireNonNull(poolCode, "poolCode must not be null");
        occurredAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        metadata = Objects.requireNonNull(metadata, "metadata must not be null");
    }
}
