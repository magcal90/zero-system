package com.zero.common.domain.events.pool;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/**
 * Snapshot of a pool after recording bet activity.
 */
public record PoolUpdatedData(
        String poolId,
        String poolType,
        BigDecimal totalStake,
        Map<String, BigDecimal> selectionTotals,
        Instant updatedAt) {

    public PoolUpdatedData {
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(poolType, "poolType");
        Objects.requireNonNull(totalStake, "totalStake");
        Objects.requireNonNull(selectionTotals, "selectionTotals");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
