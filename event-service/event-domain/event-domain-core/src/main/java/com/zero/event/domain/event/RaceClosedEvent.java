package com.zero.event.domain.event;

import com.zero.event.domain.model.LifecycleMetadata;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record RaceClosedEvent(UUID eventId,
                              UUID raceId,
                              UUID meetingId,
                              int raceNumber,
                              List<UUID> poolIds,
                              Instant occurredAt,
                              LifecycleMetadata metadata) implements RaceDomainEvent {

    public RaceClosedEvent {
        eventId = Objects.requireNonNull(eventId, "eventId must not be null");
        raceId = Objects.requireNonNull(raceId, "raceId must not be null");
        meetingId = Objects.requireNonNull(meetingId, "meetingId must not be null");
        poolIds = poolIds == null ? List.of() : List.copyOf(poolIds);
        occurredAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        metadata = Objects.requireNonNull(metadata, "metadata must not be null");
    }
}
