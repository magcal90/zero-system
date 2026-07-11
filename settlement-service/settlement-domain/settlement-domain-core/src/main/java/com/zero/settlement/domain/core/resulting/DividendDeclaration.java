package com.zero.settlement.domain.core.resulting;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/**
 * Value object representing a declared dividend for a pool.
 */
public record DividendDeclaration(String poolId,
                                  String raceId,
                                  Instant declaredAt,
                                  Map<Integer, BigDecimal> dividends,
                                  String ruleVersion,
                                  String roundingMode,
                                  String currency,
                                  BigDecimal carryForwardAmount,
                                  boolean carryForward) {

    public DividendDeclaration {
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(raceId, "raceId");
        Objects.requireNonNull(declaredAt, "declaredAt");
        dividends = dividends == null ? Map.of() : Map.copyOf(dividends);
        if (currency != null && currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code when provided");
        }
        carryForwardAmount = carryForwardAmount == null ? BigDecimal.ZERO : carryForwardAmount;
    }

    public boolean hasAnyDividend() {
        return !dividends.isEmpty();
    }
}
