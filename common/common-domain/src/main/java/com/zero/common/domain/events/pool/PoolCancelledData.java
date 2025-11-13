package com.zero.common.domain.events.pool;

import java.time.Instant;
import java.util.Objects;

/**
 * Event payload emitted when a pool is cancelled or abandoned.
 */
public record PoolCancelledData(String poolId,
                                String raceId,
                                String poolCode,
                                String reason,
                                Instant cancelledAt) {

    public PoolCancelledData {
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(raceId, "raceId");
        Objects.requireNonNull(poolCode, "poolCode");
        Objects.requireNonNull(cancelledAt, "cancelledAt");
        reason = normalise(reason);
    }

    private static String normalise(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
