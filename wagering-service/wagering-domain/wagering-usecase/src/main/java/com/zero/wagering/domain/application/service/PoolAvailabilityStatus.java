package com.zero.wagering.domain.application.service;

import java.time.Instant;
import java.util.Objects;

/**
 * Snapshot of the downstream pool state.
 */
public record PoolAvailabilityStatus(String poolId,
                                     String raceId,
                                     boolean acceptingBets,
                                     Instant closeAt) {

    public PoolAvailabilityStatus {
        Objects.requireNonNull(poolId, "poolId");
    }

    public static PoolAvailabilityStatus open(String poolId, String raceId, Instant closeAt) {
        return new PoolAvailabilityStatus(poolId, raceId, true, closeAt);
    }

    public static PoolAvailabilityStatus closed(String poolId, String raceId, Instant closeAt) {
        return new PoolAvailabilityStatus(poolId, raceId, false, closeAt);
    }
}
