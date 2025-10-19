package com.zero.eventinfo.application.port.in.command;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record PoolTotalsProjectionCommand(UUID raceId,
                                          UUID poolId,
                                          String poolCode,
                                          long totalStakeCents,
                                          Instant updatedAt) {
    public PoolTotalsProjectionCommand {
        raceId = Objects.requireNonNull(raceId, "raceId must not be null");
        poolId = Objects.requireNonNull(poolId, "poolId must not be null");
        poolCode = Objects.requireNonNull(poolCode, "poolCode must not be null");
        if (poolCode.isBlank()) {
            throw new IllegalArgumentException("poolCode must not be blank");
        }
        if (totalStakeCents < 0) {
            throw new IllegalArgumentException("totalStakeCents must be non-negative");
        }
        updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
    }
}
