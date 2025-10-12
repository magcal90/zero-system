package com.zero.common.domain.events.race;

import java.util.Objects;

/**
 * Individual runner placing result for a race.
 */
public record RaceRunnerResult(Integer position,
                               String runnerNumber,
                               boolean deadHeat) {

    public RaceRunnerResult {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(runnerNumber, "runnerNumber");
    }
}
