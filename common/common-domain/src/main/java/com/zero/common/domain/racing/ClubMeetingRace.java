package com.zero.common.domain.racing;

import java.time.Instant;
import java.util.Objects;

/**
 * Race entry contained within a club meeting snapshot.
 */
public final class ClubMeetingRace {

    private final String raceId;
    private final Instant localStartTime;
    private final Instant operatorStartTime;
    private final String status;

    public ClubMeetingRace(String raceId, Instant localStartTime, Instant operatorStartTime, String status) {
        this.raceId = Objects.requireNonNull(raceId, "raceId");
        this.localStartTime = Objects.requireNonNull(localStartTime, "localStartTime");
        this.operatorStartTime = Objects.requireNonNull(operatorStartTime, "operatorStartTime");
        this.status = Objects.requireNonNull(status, "status");
    }

    public String raceId() {
        return raceId;
    }

    public Instant localStartTime() {
        return localStartTime;
    }

    public Instant operatorStartTime() {
        return operatorStartTime;
    }

    public String status() {
        return status;
    }
}
