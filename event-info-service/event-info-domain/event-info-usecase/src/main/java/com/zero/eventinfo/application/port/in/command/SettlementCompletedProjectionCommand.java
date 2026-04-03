package com.zero.eventinfo.application.port.in.command;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record SettlementCompletedProjectionCommand(UUID poolId,
                                                   long totalPayoutCents,
                                                   Instant completedAt) {
    public SettlementCompletedProjectionCommand {
        poolId = Objects.requireNonNull(poolId, "poolId must not be null");
        if (totalPayoutCents < 0) {
            throw new IllegalArgumentException("totalPayoutCents must be non-negative");
        }
        completedAt = Objects.requireNonNull(completedAt, "completedAt must not be null");
    }
}
