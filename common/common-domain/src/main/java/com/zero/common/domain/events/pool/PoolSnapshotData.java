package com.zero.common.domain.events.pool;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/**
 * Event payload capturing the state of a pool at lock/result time.
 */
public record PoolSnapshotData(String poolId,
                               String raceId,
                               String poolType,
                               BigDecimal grossTotal,
                               BigDecimal netTotal,
                               Map<Integer, BigDecimal> selectionTotals,
                               String state,
                               Instant snapshotAt,
                               Long totalBets,
                               String currency,
                               BigDecimal commissionRate) {

    public PoolSnapshotData {
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(raceId, "raceId");
        Objects.requireNonNull(poolType, "poolType");
        selectionTotals = selectionTotals == null ? Map.of() : Map.copyOf(selectionTotals);
        if (currency != null && currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code when provided");
        }
        commissionRate = commissionRate == null ? BigDecimal.ZERO : commissionRate;
    }
}
