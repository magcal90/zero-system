package com.zero.event.application.port.in.command;

import com.zero.event.domain.model.LifecycleMetadata;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record CancelRaceCommand(UUID raceId,
                                String reason,
                                Instant occurredAt,
                                String correlationId,
                                String causationId) {

    public CancelRaceCommand {
        raceId = Objects.requireNonNull(raceId, "raceId must not be null");
        occurredAt = occurredAt == null ? Instant.now() : occurredAt;
    }

    public LifecycleMetadata metadata() {
        return new LifecycleMetadata(correlationId, causationId);
    }
}
