package com.zero.eventinfo.application.port.in.command;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record DividendDeclaredProjectionCommand(UUID raceId,
                                                UUID poolId,
                                                long declaredDividendCents,
                                                Instant declaredAt) {
    public DividendDeclaredProjectionCommand {
        Objects.requireNonNull(raceId, "raceId must not be null");
        Objects.requireNonNull(poolId, "poolId must not be null");
        if (declaredDividendCents < 0) {
            throw new IllegalArgumentException("declaredDividendCents must be non-negative");
        }
        Objects.requireNonNull(declaredAt, "declaredAt must not be null");
    }
}
