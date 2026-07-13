package com.zero.settlement.domain.core.resulting;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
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
                                  boolean carryForward,
                                  List<DividendDeclarationLine> resultRows,
                                  String poolOutcome) {

    public DividendDeclaration {
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(raceId, "raceId");
        Objects.requireNonNull(declaredAt, "declaredAt");
        dividends = dividends == null ? Map.of() : Map.copyOf(dividends);
        resultRows = resultRows == null ? List.of() : List.copyOf(resultRows);
        if (currency != null && currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code when provided");
        }
        carryForwardAmount = carryForwardAmount == null ? BigDecimal.ZERO : carryForwardAmount;
        poolOutcome = poolOutcome == null ? (carryForward ? "CARRY_FORWARD" : "PAYABLE") : poolOutcome;
    }

    public DividendDeclaration(String poolId,
                               String raceId,
                               Instant declaredAt,
                               Map<Integer, BigDecimal> dividends,
                               String ruleVersion,
                               String roundingMode,
                               String currency,
                               BigDecimal carryForwardAmount,
                               boolean carryForward) {
        this(poolId, raceId, declaredAt, dividends, ruleVersion, roundingMode, currency,
                carryForwardAmount, carryForward, List.of(), carryForward ? "CARRY_FORWARD" : "PAYABLE");
    }

    public boolean hasAnyDividend() {
        return !dividends.isEmpty();
    }
}
