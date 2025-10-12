package com.zero.common.domain.bets;

import java.util.Objects;

/**
 * Single leg definition within a multi-leg bet.
 */
public final class MultiLegBetLeg {

    private final int legNumber;
    private final String raceId;
    private final String poolId;
    private final MultiLegBetLegStatus status;

    public MultiLegBetLeg(int legNumber, String raceId, String poolId, MultiLegBetLegStatus status) {
        this.legNumber = legNumber;
        this.raceId = Objects.requireNonNull(raceId, "raceId");
        this.poolId = Objects.requireNonNull(poolId, "poolId");
        this.status = Objects.requireNonNull(status, "status");
    }

    public int legNumber() {
        return legNumber;
    }

    public String raceId() {
        return raceId;
    }

    public String poolId() {
        return poolId;
    }

    public MultiLegBetLegStatus status() {
        return status;
    }
}
