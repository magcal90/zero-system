package com.zero.eventinfo.application.port.in.command;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record DividendDeclaredProjectionCommand(UUID raceId,
                                                UUID poolId,
                                                long declaredDividendCents,
                                                Instant declaredAt) {
    public DividendDeclaredProjectionCommand {
        raceId = Objects.requireNonNull(raceId, "raceId must not be null");
        poolId = Objects.requireNonNull(poolId, "poolId must not be null");
        if (declaredDividendCents < 0) {
            throw new IllegalArgumentException("declaredDividendCents must be non-negative");
        }
        declaredAt = Objects.requireNonNull(declaredAt, "declaredAt must not be null");
    }
}
