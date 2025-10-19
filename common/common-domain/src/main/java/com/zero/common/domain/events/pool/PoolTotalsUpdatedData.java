package com.zero.common.domain.events.pool;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/**
 * Event payload broadcasting aggregated pool totals.
 */
public record PoolTotalsUpdatedData(String poolId,
                                    String poolType,
                                    BigDecimal grossPool,
                                    BigDecimal netPool,
                                    Map<String, BigDecimal> selectionTotals,
                                    Instant updatedAt) {

    public PoolTotalsUpdatedData {
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(poolType, "poolType");
        Objects.requireNonNull(grossPool, "grossPool");
        Objects.requireNonNull(netPool, "netPool");
        selectionTotals = selectionTotals == null ? Map.of() : Map.copyOf(selectionTotals);
        Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
