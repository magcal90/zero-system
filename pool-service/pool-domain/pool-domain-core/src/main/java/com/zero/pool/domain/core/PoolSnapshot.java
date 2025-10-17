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
        PoolStatus status,
        BigDecimal totalStake,
        Map<Integer, BigDecimal> selectionTotals,
        long totalBets,
        String currency,
        BigDecimal commissionRate,
        String raceId,
        Instant updatedAt,
        Instant lockedAt) {

    public PoolSnapshot {
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(poolType, "poolType");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(totalStake, "totalStake");
        Objects.requireNonNull(selectionTotals, "selectionTotals");
        Objects.requireNonNull(commissionRate, "commissionRate");
        Objects.requireNonNull(updatedAt, "updatedAt");
        selectionTotals = Map.copyOf(selectionTotals);
    }
}
