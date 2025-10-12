package com.zero.common.domain.events.race;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Event payload emitted when a race is closed.
 */
public record RaceClosedData(String raceId,
                             List<String> poolIds,
                             Instant closedAt,
                             String closureReason) {

    public RaceClosedData {
        Objects.requireNonNull(raceId, "raceId");
        poolIds = poolIds == null ? List.of() : List.copyOf(poolIds);
        Objects.requireNonNull(closureReason, "closureReason");
    }
}
