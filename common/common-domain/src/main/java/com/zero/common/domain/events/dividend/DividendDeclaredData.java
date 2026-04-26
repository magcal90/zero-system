package com.zero.common.domain.events.dividend;

import com.zero.common.domain.bets.CanonicalSelectionRef;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Event payload emitted when dividends are declared for a pool.
 */
public record DividendDeclaredData(String poolId,
                                   String raceId,
                                   Instant declaredAt,
                                   Map<Integer, BigDecimal> dividends,
                                   List<SelectionDividend> selectionDividends,
                                   String ruleVersion,
                                   String roundingMode,
                                   String currency,
                                   BigDecimal carryForwardAmount,
                                   boolean carryForward,
                                   int resultVersion,
                                   int dividendVersion,
                                   int previousDividendVersion) {

    public DividendDeclaredData {
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(raceId, "raceId");
        dividends = dividends == null ? Map.of() : Map.copyOf(dividends);
        selectionDividends = selectionDividends == null ? List.of() : List.copyOf(selectionDividends);
        if (currency != null && currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code when provided");
        }
        carryForwardAmount = carryForwardAmount == null ? BigDecimal.ZERO : carryForwardAmount;
        if (resultVersion < 1) {
            throw new IllegalArgumentException("resultVersion must be >= 1");
        }
        if (dividendVersion < 1) {
            throw new IllegalArgumentException("dividendVersion must be >= 1");
        }
        if (previousDividendVersion < 0) {
            throw new IllegalArgumentException("previousDividendVersion must be >= 0");
        }
        if (previousDividendVersion >= dividendVersion) {
            throw new IllegalArgumentException("previousDividendVersion must be < dividendVersion");
        }
    }

    public DividendDeclaredData(String poolId,
                                String raceId,
                                Instant declaredAt,
                                Map<Integer, BigDecimal> dividends,
                                String ruleVersion,
                                String roundingMode,
                                String currency,
                                BigDecimal carryForwardAmount,
                                boolean carryForward,
                                int resultVersion,
                                int dividendVersion,
                                int previousDividendVersion) {
        this(poolId, raceId, declaredAt, dividends, List.of(), ruleVersion, roundingMode, currency,
                carryForwardAmount, carryForward, resultVersion, dividendVersion, previousDividendVersion);
    }

    public record SelectionDividend(String selectionKey,
                                    long selectionMask1,
                                    long selectionMask2,
                                    long selectionMask3,
                                    long selectionMask4,
                                    BigDecimal dividend) {
        public SelectionDividend {
            Objects.requireNonNull(dividend, "dividend");
            selectionKey = selectionKey == null || selectionKey.isBlank() ? null : selectionKey.trim().toUpperCase(java.util.Locale.ROOT);
        }

        public SelectionDividend(String selectionKey, BigDecimal dividend) {
            this(selectionKey, mask(selectionKey, 1), mask(selectionKey, 2), mask(selectionKey, 3), mask(selectionKey, 4), dividend);
        }

        public static SelectionDividend fromSelectionRef(String selectionKey,
                                                         CanonicalSelectionRef selectionRef,
                                                         BigDecimal dividend) {
            return new SelectionDividend(
                    selectionKey,
                    mask(selectionRef, 1),
                    mask(selectionRef, 2),
                    mask(selectionRef, 3),
                    mask(selectionRef, 4),
                    dividend
            );
        }
    }

    private static long mask(String selectionKey, int position) {
        return CanonicalSelectionRef.fromSelectionKey(selectionKey)
                .map(selectionRef -> mask(selectionRef, position))
                .orElse(0L);
    }

    private static long mask(CanonicalSelectionRef selectionRef, int position) {
        if (selectionRef == null) {
            return 0L;
        }
        return switch (position) {
            case 1 -> selectionRef.selectionMask1();
            case 2 -> selectionRef.selectionMask2();
            case 3 -> selectionRef.selectionMask3();
            case 4 -> selectionRef.selectionMask4();
            default -> 0L;
        };
    }
}
