package com.zero.settlement.domain.application.service.model;

import com.zero.settlement.domain.core.resulting.DividendDeclarationLine;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable representation of a declared dividend persisted for audit.
 */
public record DividendRecord(String dividendId,
                             String poolId,
                             String raceId,
                             Instant declaredAt,
                             Map<Integer, BigDecimal> dividends,
                             String ruleVersion,
                             String roundingMode,
                             String currency,
                             BigDecimal carryForwardAmount,
                             boolean carryForward,
                             List<DividendDeclarationLine> resultRows,
                             String poolOutcome,
                             String poolType) {

    public DividendRecord {
        Objects.requireNonNull(dividendId, "dividendId");
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(raceId, "raceId");
        Objects.requireNonNull(declaredAt, "declaredAt");
        dividends = dividends == null ? Map.of() : Map.copyOf(dividends);
        if (currency != null && currency.length() != 3) {
            throw new IllegalArgumentException("currency must be 3-letter ISO code when provided");
        }
        carryForwardAmount = carryForwardAmount == null ? BigDecimal.ZERO : carryForwardAmount;
        resultRows = resultRows == null ? List.of() : List.copyOf(resultRows);
        poolOutcome = poolOutcome == null ? (carryForward ? "CARRY_FORWARD" : "PAYABLE") : poolOutcome;
        poolType = poolType == null || poolType.isBlank() ? null : poolType.trim().toUpperCase(java.util.Locale.ROOT);
    }

    public DividendRecord(String dividendId,
                          String poolId,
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
        this(dividendId, poolId, raceId, declaredAt, dividends, ruleVersion, roundingMode, currency,
                carryForwardAmount, carryForward, resultRows, poolOutcome, null);
    }

    public DividendRecord(String dividendId,
                          String poolId,
                          String raceId,
                          Instant declaredAt,
                          Map<Integer, BigDecimal> dividends,
                          String ruleVersion,
                          String roundingMode,
                          String currency,
                          BigDecimal carryForwardAmount,
                          boolean carryForward) {
        this(dividendId, poolId, raceId, declaredAt, dividends, ruleVersion, roundingMode, currency,
                carryForwardAmount, carryForward, List.of(), carryForward ? "CARRY_FORWARD" : "PAYABLE", null);
    }
}
