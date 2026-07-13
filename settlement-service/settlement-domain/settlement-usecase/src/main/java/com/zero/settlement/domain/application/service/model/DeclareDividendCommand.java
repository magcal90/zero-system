package com.zero.settlement.domain.application.service.model;

import com.zero.settlement.domain.core.resulting.DividendDeclarationLine;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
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
                                     Instant declaredAt,
                                     List<DividendDeclarationLine> resultRows,
                                     String poolOutcome,
                                     String poolType) {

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
        resultRows = resultRows == null ? List.of() : List.copyOf(resultRows);
        poolOutcome = poolOutcome == null ? (carryForward ? "CARRY_FORWARD" : "PAYABLE") : poolOutcome;
        poolType = poolType == null || poolType.isBlank() ? null : poolType.trim().toUpperCase(java.util.Locale.ROOT);
        if (dividends.isEmpty() && !carryForward && carryForwardAmount.signum() <= 0 && !"VOID_REFUND".equals(poolOutcome)) {
            throw new IllegalArgumentException("dividends must contain entries unless the pool is carried forward");
        }
    }

    public DeclareDividendCommand(String poolId,
                                  String raceId,
                                  Map<Integer, BigDecimal> dividends,
                                  String ruleVersion,
                                  String roundingMode,
                                  String currency,
                                  BigDecimal carryForwardAmount,
                                  boolean carryForward,
                                  Instant declaredAt,
                                  List<DividendDeclarationLine> resultRows,
                                  String poolOutcome) {
        this(poolId, raceId, dividends, ruleVersion, roundingMode, currency,
                carryForwardAmount, carryForward, declaredAt, resultRows, poolOutcome, null);
    }

    public DeclareDividendCommand(String poolId,
                                  String raceId,
                                  Map<Integer, BigDecimal> dividends,
                                  String ruleVersion,
                                  String roundingMode,
                                  String currency,
                                  BigDecimal carryForwardAmount,
                                  boolean carryForward,
                                  Instant declaredAt) {
        this(poolId, raceId, dividends, ruleVersion, roundingMode, currency,
                carryForwardAmount, carryForward, declaredAt, List.of(), carryForward ? "CARRY_FORWARD" : "PAYABLE", null);
    }
}
