package com.zero.eventinfo.application.port.in.command;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

public record RaceStatusProjectionCommand(UUID raceId,
                                          UUID meetingId,
                                          int raceNumber,
                                          OffsetDateTime scheduledStartTime,
                                          String meetingName,
                                          String venue,
                                          Instant occurredAt) {
    public RaceStatusProjectionCommand {
        raceId = Objects.requireNonNull(raceId, "raceId must not be null");
        meetingId = Objects.requireNonNull(meetingId, "meetingId must not be null");
        if (raceNumber <= 0) {
            throw new IllegalArgumentException("raceNumber must be positive");
        }
        scheduledStartTime = Objects.requireNonNull(scheduledStartTime, "scheduledStartTime must not be null");
        occurredAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }
}
