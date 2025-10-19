package com.zero.eventinfo.application.port.in.command;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record BetSettledProjectionCommand(UUID raceId,
                                          long payoutCents,
                                          Instant occurredAt) {
    public BetSettledProjectionCommand {
        raceId = Objects.requireNonNull(raceId, "raceId must not be null");
        if (payoutCents < 0) {
            throw new IllegalArgumentException("payoutCents must be non-negative");
        }
        occurredAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }
}
