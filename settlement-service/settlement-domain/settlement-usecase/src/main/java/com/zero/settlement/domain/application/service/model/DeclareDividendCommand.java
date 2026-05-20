package com.zero.settlement.domain.application.service.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/**
 * Command containing the inputs required to declare dividends for a pool.
 */
public record DeclareDividendCommand(String poolId,
                                     String raceId,
                                     Map<Integer, BigDecimal> dividends,
                                     String ruleVersion,
                                     String roundingMode,
                                     String currency,
                                     BigDecimal carryForwardAmount,
                                     boolean carryForward,
                                     Instant declaredAt) {

    public DeclareDividendCommand {
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(raceId, "raceId");
        dividends = dividends == null ? Map.of() : Map.copyOf(dividends);
        Objects.requireNonNull(ruleVersion, "ruleVersion");
        Objects.requireNonNull(roundingMode, "roundingMode");
        Objects.requireNonNull(currency, "currency");
        if (currency.length() != 3) {
            throw new IllegalArgumentException("currency must be 3-letter ISO code");
        }
        carryForwardAmount = carryForwardAmount == null ? BigDecimal.ZERO : carryForwardAmount;
        if (dividends.isEmpty() && !carryForward && carryForwardAmount.signum() <= 0) {
            throw new IllegalArgumentException("dividends must contain entries unless the pool is carried forward");
        }
    }
}
