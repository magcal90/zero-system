package com.zero.dividend.domain.core;

import com.zero.common.domain.SelectionIndexResolver;
import com.zero.common.domain.bets.BetTypeDefinition;
import com.zero.common.domain.bets.BetSelectionBitmapCodec;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.events.race.RaceRunnerResult;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Domain service responsible for turning pool snapshots and winning selections
 * into a dividend declaration.
 */
public final class DividendCalculator {

    private static final String DEFAULT_ROUNDING = "WHOLE_DOLLAR_DOWN";
    private static final int DEFAULT_PLACE_SLOTS = 3;

    public DividendDeclaration declare(DividendContext context) {
        Objects.requireNonNull(context, "context");

        BetPoolType poolType = parsePoolType(context.poolType());
        DividendPayout payout = switch (poolType) {
            case PLACE -> computePlaceDividends(context);
            case WIN -> computeWinDividends(context);
            case FORECAST -> computeForecastDividends(context);
            case PLACE_FORECAST -> computePlaceForecastDividends(context);
            case TIERCE -> computeTierceDividends(context);
            case TRIO -> computeTrioDividends(context);
            case QUARTET -> computeQuartetDividends(context);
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

    private DividendPayout computeForecastDividends(DividendContext context) {
        List<Integer> topTwo = topFinishers(context.placings(), 2);
        if (topTwo.size() < 2) {
            return new DividendPayout(Map.of(), context.netPool());
        }
        List<Set<Integer>> winningSelections = List.of(Set.copyOf(List.of(
                encodedSelectionIndex(BetTypeDefinition.FCT, SelectionFormat.SIMPLE, topTwo.get(0) + "-" + topTwo.get(1)),
                encodedSelectionIndex(BetTypeDefinition.FCT, SelectionFormat.SIMPLE, topTwo.get(1) + "-" + topTwo.get(0)),
                selectionKeyIndex(sortedKey(topTwo))
        )));
        return distributeShareAcrossSelectionIndexes(context.netPool(), winningSelections, context.selectionTotals());
    }

    private DividendPayout computePlaceForecastDividends(DividendContext context) {
        List<Integer> topThree = topFinishers(context.placings(), 3);
        if (topThree.size() < 3) {
            return new DividendPayout(Map.of(), context.netPool());
        }

        BigDecimal perShare = safeDivide(context.netPool(), BigDecimal.valueOf(3));
        BigDecimal carry = BigDecimal.ZERO;
        Map<Integer, BigDecimal> dividends = new LinkedHashMap<>();
        List<List<Integer>> pairs = List.of(
                List.of(topThree.get(0), topThree.get(1)),
                List.of(topThree.get(0), topThree.get(2)),
                List.of(topThree.get(1), topThree.get(2))
        );
        for (List<Integer> pair : pairs) {
            DividendPayout payout = distributeShareAcrossSelectionIndexes(
                    perShare,
                    List.of(unorderedWinnerIndexes(BetTypeDefinition.PFT, pair)),
                    context.selectionTotals()
            );
            dividends.putAll(payout.dividends());
            carry = carry.add(payout.carryForward());
        }
        return new DividendPayout(dividends, carry);
    }

    private DividendPayout computeTierceDividends(DividendContext context) {
        List<Integer> topThree = topFinishers(context.placings(), 3);
        if (topThree.size() < 3) {
            return new DividendPayout(Map.of(), context.netPool());
        }
        return distributeShareAcrossSelectionIndexes(
                context.netPool(),
                List.of(orderedWinnerIndexes(BetTypeDefinition.TCE, topThree)),
                context.selectionTotals()
        );
    }

    private DividendPayout computeTrioDividends(DividendContext context) {
        List<Integer> topThree = topFinishers(context.placings(), 3);
        if (topThree.size() < 3) {
            return new DividendPayout(Map.of(), context.netPool());
        }
        return distributeShareAcrossSelectionIndexes(
                context.netPool(),
                List.of(unorderedWinnerIndexes(BetTypeDefinition.TRI, topThree)),
                context.selectionTotals()
        );
    }

    private DividendPayout computeQuartetDividends(DividendContext context) {
        List<Integer> topFour = topFinishers(context.placings(), 4);
        if (topFour.size() < 4) {
            return new DividendPayout(Map.of(), context.netPool());
        }
        return distributeShareAcrossSelectionIndexes(
                context.netPool(),
                List.of(orderedWinnerIndexes(BetTypeDefinition.QTT, topFour)),
                context.selectionTotals()
        );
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
        BigDecimal roundedDividend = roundDownToWholeDollar(rawDividend);

        Map<Integer, BigDecimal> dividends = selectionIndexes.stream()
                .collect(Collectors.toMap(
                        key -> key,
                        key -> roundedDividend,
                        (left, right) -> left,
                        LinkedHashMap::new
                ));
        return new DividendPayout(dividends, BigDecimal.ZERO);
    }

    private DividendPayout distributeShareAcrossSelectionIndexes(BigDecimal share,
                                                                 List<Set<Integer>> winningSelections,
                                                                 Map<Integer, BigDecimal> selectionTotals) {
        if (share == null || share.signum() <= 0) {
            return new DividendPayout(Map.of(), BigDecimal.ZERO);
        }
        if (winningSelections == null || winningSelections.isEmpty()) {
            return new DividendPayout(Map.of(), share);
        }

        BigDecimal totalUnits = BigDecimal.ZERO;
        for (Set<Integer> alternatives : winningSelections) {
            BigDecimal winningUnits = alternatives.stream()
                    .map(selectionTotals::get)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            totalUnits = totalUnits.add(winningUnits);
        }
        if (totalUnits.signum() <= 0) {
            return new DividendPayout(Map.of(), share);
        }

        BigDecimal roundedDividend = roundDownToWholeDollar(safeDivide(share, totalUnits));
        Map<Integer, BigDecimal> dividends = new LinkedHashMap<>();
        for (Set<Integer> alternatives : winningSelections) {
            for (Integer selectionIndex : alternatives) {
                if (selectionIndex != null && selectionIndex > 0) {
                    dividends.put(selectionIndex, roundedDividend);
                }
            }
        }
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

    private List<Integer> topFinishers(List<RaceRunnerResult> placings, int count) {
        return placings.stream()
                .filter(result -> result.position() != null && result.position() >= 1 && result.position() <= count)
                .sorted(java.util.Comparator.comparingInt(RaceRunnerResult::position))
                .map(this::parseRunnerIndex)
                .filter(OptionalInt::isPresent)
                .map(OptionalInt::getAsInt)
                .limit(count)
                .toList();
    }

    private Set<Integer> unorderedWinnerIndexes(BetTypeDefinition type, List<Integer> runners) {
        List<Integer> sorted = runners.stream().sorted().toList();
        return winnerIndexes(type, sortedKey(sorted), sorted);
    }

    private Set<Integer> orderedWinnerIndexes(BetTypeDefinition type, List<Integer> runners) {
        return winnerIndexes(type, orderedKey(runners), runners);
    }

    private Set<Integer> winnerIndexes(BetTypeDefinition type, String selectionKey, List<Integer> orderedRunners) {
        Set<Integer> indexes = new LinkedHashSet<>();
        indexes.add(selectionKeyIndex(selectionKey));
        indexes.add(encodedSelectionIndex(type, SelectionFormat.SIMPLE, orderedKey(orderedRunners)));
        return indexes.stream()
                .filter(index -> index > 0)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private int selectionKeyIndex(String selectionKey) {
        return SelectionIndexResolver.resolveSelectionKey(selectionKey).orElse(-1);
    }

    private int encodedSelectionIndex(BetTypeDefinition type, SelectionFormat format, String display) {
        return SelectionIndexResolver.resolveFromMasks(
                BetSelectionBitmapCodec.encode(type, format, display),
                format
        ).orElse(-1);
    }

    private String orderedKey(List<Integer> runners) {
        return runners.stream()
                .map(String::valueOf)
                .collect(Collectors.joining("-"));
    }

    private String sortedKey(List<Integer> runners) {
        return runners.stream()
                .sorted()
                .map(String::valueOf)
                .collect(Collectors.joining("-"));
    }

    private BigDecimal roundDownToWholeDollar(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return value.setScale(0, RoundingMode.DOWN).setScale(2, RoundingMode.UNNECESSARY);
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
