package com.zero.pool.domain.core;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Aggregate maintaining total stake information for a single betting pool.
 */
public class PoolLedger {

    private final String poolId;
    private final String poolType;
    private BigDecimal totalStake;
    private final Map<String, BigDecimal> selectionTotals;
    private Instant updatedAt;

    private PoolLedger(String poolId,
                       String poolType,
                       BigDecimal totalStake,
                       Map<String, BigDecimal> selectionTotals,
                       Instant updatedAt) {
        this.poolId = Objects.requireNonNull(poolId, "poolId");
        this.poolType = Objects.requireNonNull(poolType, "poolType");
        this.totalStake = totalStake == null ? BigDecimal.ZERO : totalStake;
        this.selectionTotals = new HashMap<>(selectionTotals == null ? Map.of() : selectionTotals);
        this.updatedAt = updatedAt == null ? Instant.now() : updatedAt;
    }

    public static PoolLedger create(String poolId, String poolType) {
        return new PoolLedger(poolId, poolType, BigDecimal.ZERO, Map.of(), Instant.now());
    }

    public static PoolLedger restore(String poolId,
                                     String poolType,
                                     BigDecimal totalStake,
                                     Map<String, BigDecimal> selectionTotals,
                                     Instant updatedAt) {
        return new PoolLedger(poolId, poolType, totalStake, selectionTotals, updatedAt);
    }

    public PoolSnapshot recordStake(String selectionKey, BigDecimal stake) {
        Objects.requireNonNull(selectionKey, "selectionKey");
        Objects.requireNonNull(stake, "stake");
        if (stake.signum() <= 0) {
            throw new IllegalArgumentException("stake must be positive");
        }
        totalStake = totalStake.add(stake);
        selectionTotals.merge(selectionKey, stake, BigDecimal::add);
        updatedAt = Instant.now();
        return snapshot();
    }

    public PoolSnapshot snapshot() {
        return new PoolSnapshot(poolId, poolType, totalStake, Map.copyOf(selectionTotals), updatedAt);
    }
}
