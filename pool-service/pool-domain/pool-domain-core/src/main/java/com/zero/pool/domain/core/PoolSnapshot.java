package com.zero.pool.domain.core;

import com.zero.common.domain.bets.CanonicalSelectionRef;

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
        Map<String, BigDecimal> selectionTotals,
        Map<CanonicalSelectionRef, BigDecimal> selectionRefTotals,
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
        Objects.requireNonNull(selectionRefTotals, "selectionRefTotals");
        Objects.requireNonNull(commissionRate, "commissionRate");
        Objects.requireNonNull(updatedAt, "updatedAt");
        selectionTotals = Map.copyOf(selectionTotals);
        selectionRefTotals = Map.copyOf(selectionRefTotals);
    }
}
