package com.zero.event.domain.event;

import com.zero.event.domain.model.LifecycleMetadata;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record RaceResultPublishedEvent(UUID eventId,
                                       UUID raceId,
                                       UUID meetingId,
                                       int raceNumber,
                                       String officialOutcome,
                                       String sourceSystem,
                                       String remarks,
                                       Instant occurredAt,
                                       LifecycleMetadata metadata) implements RaceDomainEvent {

    public RaceResultPublishedEvent {
        eventId = Objects.requireNonNull(eventId, "eventId must not be null");
        raceId = Objects.requireNonNull(raceId, "raceId must not be null");
        meetingId = Objects.requireNonNull(meetingId, "meetingId must not be null");
        officialOutcome = Objects.requireNonNull(officialOutcome, "officialOutcome must not be null");
        if (officialOutcome.isBlank()) {
            throw new IllegalArgumentException("officialOutcome must not be blank");
        }
        officialOutcome = officialOutcome.trim();
        occurredAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        metadata = Objects.requireNonNull(metadata, "metadata must not be null");
    }
}
