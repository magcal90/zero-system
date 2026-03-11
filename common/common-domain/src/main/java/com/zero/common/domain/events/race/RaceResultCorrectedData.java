package com.zero.common.domain.events.race;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Event payload emitted when race results are officially corrected.
 */
public record RaceResultCorrectedData(String raceId,
                                      Integer previousResultVersion,
                                      Integer correctedResultVersion,
                                      List<RaceRunnerResult> placings,
                                      List<String> scratchedRunners,
                                      Instant correctedAt,
                                      String correctionReason,
                                      String ruleVersion) {

    public RaceResultCorrectedData {
        Objects.requireNonNull(raceId, "raceId");
        placings = placings == null ? List.of() : List.copyOf(placings);
        scratchedRunners = scratchedRunners == null ? List.of() : List.copyOf(scratchedRunners);
    }
}
