package com.zero.common.domain.events.dividend;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/**
 * Event payload emitted when dividends are declared for a pool.
 */
public record DividendDeclaredData(String poolId,
                                   String raceId,
                                   Instant declaredAt,
                                   Map<Integer, BigDecimal> dividends,
                                   String ruleVersion,
                                   String roundingMode,
                                   String currency,
                                   BigDecimal carryForwardAmount,
                                   boolean carryForward) {

    public DividendDeclaredData {
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(raceId, "raceId");
        dividends = dividends == null ? Map.of() : Map.copyOf(dividends);
        if (currency != null && currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code when provided");
        }
        carryForwardAmount = carryForwardAmount == null ? BigDecimal.ZERO : carryForwardAmount;
    }
}
