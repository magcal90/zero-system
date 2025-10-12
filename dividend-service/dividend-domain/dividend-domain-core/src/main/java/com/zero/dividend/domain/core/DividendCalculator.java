package com.zero.dividend.domain.core;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Domain service responsible for turning pool snapshots and winning selections
 * into a dividend declaration.
 */
public final class DividendCalculator {

    private static final BigDecimal TEN_CENTS = new BigDecimal("0.10");
    private static final String DEFAULT_ROUNDING = "NEAREST_TENTH";

    public DividendDeclaration declare(String poolId,
                                       String raceId,
                                       BigDecimal netPool,
                                       Map<Integer, BigDecimal> selectionTotals,
                                       Collection<Integer> winningSelections,
                                       Instant declaredAt,
                                       String ruleVersion,
                                       String currency) {
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(raceId, "raceId");
        Objects.requireNonNull(selectionTotals, "selectionTotals");
        Objects.requireNonNull(winningSelections, "winningSelections");
        Objects.requireNonNull(declaredAt, "declaredAt");

        BigDecimal effectiveNetPool = netPool == null ? BigDecimal.ZERO : netPool;
        if (winningSelections.isEmpty()) {
            return new DividendDeclaration(poolId, raceId, declaredAt, Map.of(), ruleVersion, DEFAULT_ROUNDING, currency);
        }

        Set<Integer> winners = winningSelections.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (winners.isEmpty()) {
            return new DividendDeclaration(poolId, raceId, declaredAt, Map.of(), ruleVersion, DEFAULT_ROUNDING, currency);
        }

        BigDecimal totalWinningUnits = winners.stream()
                .map(selectionTotals::get)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalWinningUnits.signum() <= 0 || effectiveNetPool.signum() <= 0) {
            return new DividendDeclaration(poolId, raceId, declaredAt, Map.of(), ruleVersion, DEFAULT_ROUNDING, currency);
        }

        BigDecimal baseDividend = effectiveNetPool
                .divide(totalWinningUnits, 8, RoundingMode.HALF_UP);

        Map<Integer, BigDecimal> dividends = winners.stream()
                .collect(Collectors.toMap(
                        key -> key,
                        key -> roundToNearestTenth(baseDividend),
                        (left, right) -> left,
                        java.util.LinkedHashMap::new
                ));

        return new DividendDeclaration(poolId, raceId, declaredAt, dividends, ruleVersion, DEFAULT_ROUNDING, currency);
    }

    private BigDecimal roundToNearestTenth(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal scaled = value.divide(TEN_CENTS, 0, RoundingMode.HALF_UP);
        return scaled.multiply(TEN_CENTS).setScale(2, RoundingMode.UNNECESSARY);
    }
}
