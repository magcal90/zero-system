package com.zero.event.application.port.in.command;

import com.zero.event.domain.model.LifecycleMetadata;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record CreateRaceCommand(UUID raceId,
                                UUID meetingId,
                                int raceNumber,
                                OffsetDateTime scheduledStartTime,
                                String meetingName,
                                String venue,
                                List<PoolDefinition> pools,
                                Instant createdAt,
                                String correlationId,
                                String causationId) {

    public CreateRaceCommand {
        Objects.requireNonNull(meetingId, "meetingId must not be null");
        Objects.requireNonNull(scheduledStartTime, "scheduledStartTime must not be null");
        if (raceNumber <= 0) {
            throw new IllegalArgumentException("raceNumber must be positive");
        }
        pools = pools == null ? List.of() : List.copyOf(pools);
        createdAt = createdAt == null ? Instant.now() : createdAt;
    }

    public LifecycleMetadata metadata() {
        return new LifecycleMetadata(correlationId, causationId);
    }

    public record PoolDefinition(UUID poolId, String poolCode) {
        public PoolDefinition {
            Objects.requireNonNull(poolId, "poolId must not be null");
            Objects.requireNonNull(poolCode, "poolCode must not be null");
        }
    }
}
