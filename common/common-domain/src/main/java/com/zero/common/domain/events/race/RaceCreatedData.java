package com.zero.common.domain.events.race;

import java.time.Instant;
import java.util.Objects;

/**
 * Emitted when the Event Service first creates a race.
 */
public record RaceCreatedData(String raceId,
                              String meetingId,
                              Integer raceNumber,
                              Instant scheduledStart,
                              String meetingName,
                              String venue,
                              Instant createdAt) {

    public RaceCreatedData {
        Objects.requireNonNull(raceId, "raceId");
        Objects.requireNonNull(meetingId, "meetingId");
        Objects.requireNonNull(raceNumber, "raceNumber");
        Objects.requireNonNull(scheduledStart, "scheduledStart");
        Objects.requireNonNull(createdAt, "createdAt");
    }
}
