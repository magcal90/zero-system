package com.zero.pool.domain.core;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable view of a pool at a point in time.
 */
public record PoolSnapshot(
        String poolId,
        String poolType,
        BigDecimal totalStake,
        Map<String, BigDecimal> selectionTotals,
        Instant updatedAt) {

    public PoolSnapshot {
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(poolType, "poolType");
        Objects.requireNonNull(totalStake, "totalStake");
        Objects.requireNonNull(selectionTotals, "selectionTotals");
        Objects.requireNonNull(updatedAt, "updatedAt");
        selectionTotals = Map.copyOf(selectionTotals);
    }
}
