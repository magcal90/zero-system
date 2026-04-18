package com.zero.event.domain.event;

import com.zero.event.domain.model.LifecycleMetadata;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

public record RaceCreatedEvent(UUID eventId,
                               UUID raceId,
                               UUID meetingId,
                               int raceNumber,
                               OffsetDateTime scheduledStartTime,
                               String meetingName,
                               String venue,
                               Instant occurredAt,
                               LifecycleMetadata metadata) implements RaceDomainEvent {

    public RaceCreatedEvent {
        Objects.requireNonNull(eventId, "eventId must not be null");
        Objects.requireNonNull(raceId, "raceId must not be null");
        Objects.requireNonNull(meetingId, "meetingId must not be null");
        Objects.requireNonNull(scheduledStartTime, "scheduledStartTime must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        Objects.requireNonNull(metadata, "metadata must not be null");
    }
}
