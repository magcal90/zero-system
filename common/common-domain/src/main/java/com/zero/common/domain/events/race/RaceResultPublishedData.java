package com.zero.common.domain.events.race;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Event payload emitted when race results are published.
 */
public record RaceResultPublishedData(String raceId,
                                      List<RaceRunnerResult> placings,
                                      List<String> scratchedRunners,
                                      Instant publishedAt,
                                      String ruleVersion) {

    public RaceResultPublishedData {
        Objects.requireNonNull(raceId, "raceId");
        placings = placings == null ? List.of() : List.copyOf(placings);
        scratchedRunners = scratchedRunners == null ? List.of() : List.copyOf(scratchedRunners);
    }
}
