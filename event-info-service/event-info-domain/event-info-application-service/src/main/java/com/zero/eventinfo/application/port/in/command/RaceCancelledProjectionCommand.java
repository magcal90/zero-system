package com.zero.eventinfo.application.port.in.command;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record RaceCancelledProjectionCommand(UUID raceId,
                                             String reason,
                                             Instant occurredAt) {
    public RaceCancelledProjectionCommand {
        raceId = Objects.requireNonNull(raceId, "raceId must not be null");
        occurredAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }
}
