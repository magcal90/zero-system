package com.zero.common.domain.events.race;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Event payload emitted when a race opens for betting.
 */
public record RaceOpenedData(String raceId,
                             String meetingId,
                             Integer raceNumber,
                             List<String> poolIds,
                             Instant scheduledStart,
                             Instant openedAt) {

    public RaceOpenedData {
        Objects.requireNonNull(raceId, "raceId");
        poolIds = poolIds == null ? List.of() : List.copyOf(poolIds);
    }
}
