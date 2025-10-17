package com.zero.event.application.port.in.command;

import com.zero.event.domain.model.LifecycleMetadata;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record PublishRaceResultCommand(UUID raceId,
                                       String officialOutcome,
                                       Instant publishedAt,
                                       String sourceSystem,
                                       String remarks,
                                       String correlationId,
                                       String causationId) {

    public PublishRaceResultCommand {
        raceId = Objects.requireNonNull(raceId, "raceId must not be null");
        officialOutcome = Objects.requireNonNull(officialOutcome, "officialOutcome must not be null");
        if (officialOutcome.isBlank()) {
            throw new IllegalArgumentException("officialOutcome must not be blank");
        }
        officialOutcome = officialOutcome.trim();
        publishedAt = publishedAt == null ? Instant.now() : publishedAt;
    }

    public LifecycleMetadata metadata() {
        return new LifecycleMetadata(correlationId, causationId);
    }
}
