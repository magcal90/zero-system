package com.zero.dividend.domain.core;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.events.race.RaceRunnerResult;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Collectors;

/**
 * Domain service responsible for turning pool snapshots and winning selections
 * into a dividend declaration.
 */
public final class DividendCalculator {

    private static final BigDecimal TEN_CENTS = new BigDecimal("0.10");
    private static final String DEFAULT_ROUNDING = "NEAREST_TENTH";
    private static final int DEFAULT_PLACE_SLOTS = 3;

    public DividendDeclaration declare(DividendContext context) {
        Objects.requireNonNull(context, "context");

        BetPoolType poolType = parsePoolType(context.poolType());
        DividendPayout payout = switch (poolType) {
            case PLACE -> computePlaceDividends(context);
            case WIN -> computeWinDividends(context);
            default -> computeDefaultDividends(context);
        };

        BigDecimal carryForward = payout.carryForward();
        Map<Integer, BigDecimal> dividends = payout.dividends();
        if (dividends.isEmpty() && carryForward.equals(BigDecimal.ZERO)) {
            carryForward = context.netPool();
        }

        return new DividendDeclaration(
                context.poolId(),
                context.raceId(),
                context.declaredAt(),
                dividends,
                context.ruleVersion(),
                DEFAULT_ROUNDING,
                context.currency(),
                carryForward,
                carryForward.signum() > 0
        );
    }

    private DividendPayout computeWinDividends(DividendContext context) {
        List<RaceRunnerResult> firstPlace = context.placings().stream()
                .filter(result -> result.position() != null && result.position() == 1)
                .toList();
        return distributeShare(context.netPool(), firstPlace, context.selectionTotals());
    }

    private DividendPayout computePlaceDividends(DividendContext context) {
        Map<Integer, List<RaceRunnerResult>> groups = groupByPosition(context.placings());
        if (groups.isEmpty()) {
            return new DividendPayout(Map.of(), context.netPool());
        }
        List<Integer> sortedPositions = new ArrayList<>(groups.keySet());
        sortedPositions.sort(Integer::compareTo);
        int slots = Math.min(DEFAULT_PLACE_SLOTS, sortedPositions.size());

        Map<Integer, BigDecimal> dividends = new LinkedHashMap<>();
        BigDecimal carry = BigDecimal.ZERO;
        BigDecimal perSlotShare = safeDivide(context.netPool(), BigDecimal.valueOf(slots));

        for (int i = 0; i < slots; i++) {
            int position = sortedPositions.get(i);
            List<RaceRunnerResult> runners = groups.get(position);
            DividendPayout payout = distributeShare(perSlotShare, runners, context.selectionTotals());
            dividends.putAll(payout.dividends());
            carry = carry.add(payout.carryForward());
        }
        return new DividendPayout(dividends, carry);
    }

    private DividendPayout computeDefaultDividends(DividendContext context) {
        List<RaceRunnerResult> winners = context.placings().stream()
                .filter(result -> result.position() != null && result.position() == 1)
                .toList();
        return distributeShare(context.netPool(), winners, context.selectionTotals());
    }

    private DividendPayout distributeShare(BigDecimal share,
                                           List<RaceRunnerResult> winners,
                                           Map<Integer, BigDecimal> selectionTotals) {
        if (share == null || share.signum() <= 0) {
            return new DividendPayout(Map.of(), BigDecimal.ZERO);
        }
        if (winners == null || winners.isEmpty()) {
            return new DividendPayout(Map.of(), share);
        }

        List<Integer> selectionIndexes = winners.stream()
                .map(this::parseRunnerIndex)
                .filter(OptionalInt::isPresent)
                .map(OptionalInt::getAsInt)
                .toList();

        if (selectionIndexes.isEmpty()) {
            return new DividendPayout(Map.of(), share);
        }

        int deadHeatCount = Math.max(1, selectionIndexes.size());
        BigDecimal totalUnits = selectionIndexes.stream()
                .map(selectionTotals::get)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalUnits.signum() <= 0) {
            return new DividendPayout(Map.of(), share);
        }

        BigDecimal effectiveUnits = totalUnits.multiply(BigDecimal.valueOf(deadHeatCount));
        if (effectiveUnits.signum() <= 0) {
            return new DividendPayout(Map.of(), share);
        }

        BigDecimal rawDividend = safeDivide(share, effectiveUnits);
        BigDecimal roundedDividend = roundToNearestTenth(rawDividend);

        Map<Integer, BigDecimal> dividends = selectionIndexes.stream()
                .collect(Collectors.toMap(
                        key -> key,
                        key -> roundedDividend,
                        (left, right) -> left,
                        LinkedHashMap::new
                ));
        return new DividendPayout(dividends, BigDecimal.ZERO);
    }

    private BetPoolType parsePoolType(String poolType) {
        try {
            return BetPoolType.valueOf(poolType);
        } catch (IllegalArgumentException | NullPointerException ex) {
            return BetPoolType.WIN;
        }
    }

    private Map<Integer, List<RaceRunnerResult>> groupByPosition(List<RaceRunnerResult> placings) {
        return placings.stream()
                .filter(result -> result.position() != null)
                .collect(Collectors.groupingBy(RaceRunnerResult::position));
    }

    private OptionalInt parseRunnerIndex(RaceRunnerResult runner) {
        if (runner == null || runner.runnerNumber() == null) {
            return OptionalInt.empty();
        }
        try {
            return OptionalInt.of(Integer.parseInt(runner.runnerNumber()));
        } catch (NumberFormatException ex) {
            return OptionalInt.empty();
        }
    }

    private BigDecimal roundToNearestTenth(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal scaled = value.divide(TEN_CENTS, 0, RoundingMode.HALF_UP);
        return scaled.multiply(TEN_CENTS).setScale(2, RoundingMode.UNNECESSARY);
    }

    private BigDecimal safeDivide(BigDecimal numerator, BigDecimal denominator) {
        if (numerator == null || denominator == null || denominator.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return numerator.divide(denominator, 8, RoundingMode.HALF_UP);
    }

    public record DividendContext(String poolId,
                                  String raceId,
                                  String poolType,
                                  BigDecimal grossPool,
                                  BigDecimal netPool,
                                  Map<Integer, BigDecimal> selectionTotals,
                                  List<RaceRunnerResult> placings,
                                  Instant declaredAt,
                                  String ruleVersion,
                                  String currency) {
    }

    private record DividendPayout(Map<Integer, BigDecimal> dividends,
                                  BigDecimal carryForward) {
    }
}
