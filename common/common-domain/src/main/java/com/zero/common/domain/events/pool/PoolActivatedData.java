package com.zero.common.domain.events.pool;

import java.time.Instant;
import java.util.Objects;

/**
 * Event payload emitted when a pool is opened for wagering.
 */
public record PoolActivatedData(String poolId,
                                String raceId,
                                String poolCode,
                                Instant activatedAt) {

    public PoolActivatedData {
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(raceId, "raceId");
        Objects.requireNonNull(poolCode, "poolCode");
        Objects.requireNonNull(activatedAt, "activatedAt");
    }
}
