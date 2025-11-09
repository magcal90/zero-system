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
                                    String currency,
                                    Instant updatedAt) {

    public PoolTotalsUpdatedData {
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(poolType, "poolType");
        Objects.requireNonNull(grossPool, "grossPool");
        Objects.requireNonNull(netPool, "netPool");
        selectionTotals = selectionTotals == null ? Map.of() : Map.copyOf(selectionTotals);
        if (currency != null && currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code");
        }
        Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
