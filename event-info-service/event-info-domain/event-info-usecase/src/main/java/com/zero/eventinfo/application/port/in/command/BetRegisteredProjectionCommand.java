package com.zero.eventinfo.application.port.in.command;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record BetRegisteredProjectionCommand(UUID poolId,
                                             long poolTotalCents,
                                             Instant occurredAt) {
    public BetRegisteredProjectionCommand {
        poolId = Objects.requireNonNull(poolId, "poolId must not be null");
        if (poolTotalCents < 0) {
            throw new IllegalArgumentException("poolTotalCents must be non-negative");
        }
        occurredAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }
}
