package com.zero.eventinfo.application.port.in.command;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record RaceResultProjectionCommand(UUID raceId,
                                          String officialOutcome,
                                          Instant publishedAt) {
    public RaceResultProjectionCommand {
        raceId = Objects.requireNonNull(raceId, "raceId must not be null");
        officialOutcome = Objects.requireNonNull(officialOutcome, "officialOutcome must not be null");
        if (officialOutcome.isBlank()) {
            throw new IllegalArgumentException("officialOutcome must not be blank");
        }
        publishedAt = Objects.requireNonNull(publishedAt, "publishedAt must not be null");
    }
}
