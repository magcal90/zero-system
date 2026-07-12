package com.zero.settlement.domain.core.resulting;

import com.zero.common.domain.SelectionIndexResolver;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.BetSelectionBitmapCodec;
import com.zero.common.domain.bets.BetTypeDefinition;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.race.RaceRunnerResult;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;

final class LocalCalculatedDividendPolicy {

    private static final int PLACE_SLOTS = 3;
    private static final int MONEY_SCALE = 2;
    private static final int CALC_SCALE = 8;

    Payout calculate(BetPoolType poolType,
                     BigDecimal netPool,
                     Map<Integer, BigDecimal> selectionTotals,
                     List<RaceRunnerResult> placings,
                     DividendCalculator.MinimumDividendPolicy minimumDividendPolicy) {
        List<SelectionAllocation> theoreticalSelections = switch (poolType) {
            case WIN -> winAllocations(placings);
            case PLACE -> placeAllocations(placings);
            case FORECAST -> forecastAllocations(placings);
            case PLACE_FORECAST -> placeForecastAllocations(placings);
            case TIERCE -> tierceAllocations(placings);
            case TRIO -> trioAllocations(placings);
            case QUARTET -> quartetAllocations(placings);
            default -> List.of();
        };
        if (theoreticalSelections.isEmpty()) {
            return new Payout(Map.of(), netPool, false);
        }

        List<SelectionAllocation> payableSelections = switch (poolType) {
            case WIN -> finalWinPayoutAllocations(theoreticalSelections, selectionTotals, placings);
            case FORECAST -> finalForecastPayoutAllocations(theoreticalSelections, selectionTotals);
            default -> finalPayoutAllocations(poolType, theoreticalSelections, selectionTotals);
        };
        List<SelectionAllocation> resultSelections = switch (poolType) {
            case WIN -> theoreticalSelections.size() == 1
                    ? winResultSelections(theoreticalSelections, selectionTotals, placings)
                    : theoreticalSelections;
            case FORECAST -> forecastResultSelections(theoreticalSelections, selectionTotals);
            default -> theoreticalSelections;
        };
        List<DividendDeclarationLine> resultRows = resultRows(
                poolType,
                netPool,
                resultSelections,
                payableSelections,
                selectionTotals,
                minimumDividendPolicy
        );
        if (payableSelections.isEmpty()
                && (poolType == BetPoolType.TIERCE || poolType == BetPoolType.TRIO || poolType == BetPoolType.QUARTET)) {
            return new Payout(Map.of(), netPool, false, resultRows);
        }
        if (payableSelections.isEmpty()) {
            return Payout.voidRefundOutcome(resultRows);
        }

        Map<Integer, BigDecimal> dividends = new LinkedHashMap<>();
        for (DividendDeclarationLine selection : resultRows) {
            if (!"PAYABLE".equals(selection.status())) {
                continue;
            }
            for (Integer selectionIndex : winnerIndexes(poolType, selection.selectionKey())) {
                if (selectionTotals.containsKey(selectionIndex)) {
                    dividends.put(selectionIndex, selection.declaredDividend());
                }
            }
        }
        return new Payout(dividends, BigDecimal.ZERO, false, resultRows);
    }

    private List<DividendDeclarationLine> resultRows(BetPoolType poolType,
                                                     BigDecimal netPool,
                                                     List<SelectionAllocation> theoreticalSelections,
                                                     List<SelectionAllocation> payableSelections,
                                                     Map<Integer, BigDecimal> selectionTotals,
                                                     DividendCalculator.MinimumDividendPolicy minimumDividendPolicy) {
        Map<String, SelectionAllocation> payableByKey = payableSelections.stream()
                .collect(Collectors.toMap(
                        SelectionAllocation::selectionKey,
                        selection -> selection,
                        (left, right) -> left,
                        LinkedHashMap::new
                ));
        List<DividendDeclarationLine> rows = new ArrayList<>();
        for (SelectionAllocation theoreticalSelection : theoreticalSelections) {
            SelectionAllocation payableSelection = payableByKey.get(theoreticalSelection.selectionKey());
            BigDecimal units = winningUnits(poolType, theoreticalSelection.selectionKey(), selectionTotals)
                    .setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
            if (payableSelection == null || units.signum() <= 0) {
                rows.add(new DividendDeclarationLine(
                        theoreticalSelection.selectionKey(),
                        theoreticalSelection.theoreticalAllocationWeight(),
                        BigDecimal.ZERO.setScale(CALC_SCALE, RoundingMode.UNNECESSARY),
                        BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.UNNECESSARY),
                        BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.UNNECESSARY),
                        BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.UNNECESSARY),
                        BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.UNNECESSARY),
                        BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.UNNECESSARY),
                        BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.UNNECESSARY),
                        "UNBACKED"
                ));
                continue;
            }
            BigDecimal allocatedNetPool = netPool.multiply(payableSelection.finalPayoutAllocationWeight())
                    .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
            BigDecimal rawDividend = allocatedNetPool.divide(units, CALC_SCALE, RoundingMode.HALF_UP);
            BigDecimal declaredDividend = rawDividend.setScale(0, RoundingMode.DOWN)
                    .setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
            declaredDividend = applyMinimumDividend(declaredDividend, rawDividend, poolType, minimumDividendPolicy);
            BigDecimal dividendPayable = declaredDividend.multiply(units).setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
            BigDecimal fraction = allocatedNetPool.subtract(dividendPayable).max(BigDecimal.ZERO)
                    .setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
            BigDecimal subsidyTopUp = dividendPayable.subtract(allocatedNetPool).max(BigDecimal.ZERO)
                    .setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
            rows.add(new DividendDeclarationLine(
                    theoreticalSelection.selectionKey(),
                    theoreticalSelection.theoreticalAllocationWeight(),
                    payableSelection.finalPayoutAllocationWeight(),
                    units,
                    rawDividend,
                    declaredDividend,
                    dividendPayable,
                    fraction,
                    subsidyTopUp,
                    "PAYABLE"
            ));
        }
        return rows;
    }

    private List<SelectionAllocation> winAllocations(List<RaceRunnerResult> placings) {
        List<Integer> firstPlace = runnersAtPosition(placings, 1);
        if (firstPlace.isEmpty()) {
            return List.of();
        }
        BigDecimal weight = BigDecimal.ONE.divide(BigDecimal.valueOf(firstPlace.size()), CALC_SCALE, RoundingMode.HALF_UP);
        return firstPlace.stream()
                .map(runner -> new SelectionAllocation("WIN:" + runner, "WIN", weight, weight))
                .toList();
    }

    private List<SelectionAllocation> placeAllocations(List<RaceRunnerResult> placings) {
        List<PositionGroup> groups = placeGroups(placings);
        if (groups.isEmpty()) {
            return List.of();
        }
        List<SelectionAllocation> selections = new ArrayList<>();
        int occupiedSlots = 0;
        for (PositionGroup group : groups) {
            int consumedSlots = Math.min(group.runners().size(), PLACE_SLOTS - occupiedSlots);
            if (consumedSlots <= 0) {
                break;
            }
            BigDecimal groupWeight = BigDecimal.valueOf(consumedSlots)
                    .divide(BigDecimal.valueOf(PLACE_SLOTS), CALC_SCALE, RoundingMode.DOWN);
            BigDecimal runnerWeight = groupWeight.divide(BigDecimal.valueOf(group.runners().size()), CALC_SCALE, RoundingMode.DOWN);
            for (Integer runner : group.runners()) {
                selections.add(new SelectionAllocation("PLACE:" + runner, "PLACE:" + group.position(), runnerWeight, runnerWeight));
            }
            occupiedSlots += consumedSlots;
        }
        return selections;
    }

    private List<SelectionAllocation> forecastAllocations(List<RaceRunnerResult> placings) {
        List<Integer> first = runnersAtPosition(placings, 1);
        if (first.isEmpty()) {
            return List.of();
        }
        if (first.size() > 1) {
            return equalAllocations(forecastPairKeys(first), "FORECAST");
        }

        List<Integer> second = runnersAtPosition(placings, 2);
        if (second.isEmpty()) {
            return List.of();
        }
        if (second.size() > 1) {
            return equalAllocations(forecastPairKeys(first, second), "FORECAST");
        }

        List<SelectionAllocation> selections = new ArrayList<>();
        selections.add(new SelectionAllocation(
                forecastPairKey(first.get(0), second.get(0)),
                "FORECAST:FALLBACK",
                BigDecimal.ONE.setScale(CALC_SCALE, RoundingMode.UNNECESSARY),
                BigDecimal.ONE.setScale(CALC_SCALE, RoundingMode.UNNECESSARY)
        ));

        List<Integer> third = runnersAtPosition(placings, 3);
        for (Integer thirdRunner : third) {
            selections.add(new SelectionAllocation(
                    forecastPairKey(first.get(0), thirdRunner),
                    "FORECAST:FALLBACK",
                    BigDecimal.ZERO.setScale(CALC_SCALE, RoundingMode.UNNECESSARY),
                    BigDecimal.ZERO.setScale(CALC_SCALE, RoundingMode.UNNECESSARY)
            ));
            selections.add(new SelectionAllocation(
                    forecastPairKey(second.get(0), thirdRunner),
                    "FORECAST:FALLBACK",
                    BigDecimal.ZERO.setScale(CALC_SCALE, RoundingMode.UNNECESSARY),
                    BigDecimal.ZERO.setScale(CALC_SCALE, RoundingMode.UNNECESSARY)
            ));
        }
        return selections;
    }

    private List<SelectionAllocation> placeForecastAllocations(List<RaceRunnerResult> placings) {
        List<PositionGroup> groups = placeGroups(placings);
        if (groups.isEmpty()) {
            return List.of();
        }
        List<Integer> placeRunners = groups.stream()
                .flatMap(group -> group.runners().stream())
                .toList();
        if (placeRunners.size() < 2) {
            return List.of();
        }

        if (groups.size() == 2 && groups.get(0).runners().size() == 2 && groups.get(1).runners().size() == 3) {
            return firstTwoAndTripleThirdPlaceForecastAllocations(groups.get(0).runners(), groups.get(1).runners());
        }

        List<String> keys = pairKeys(placeRunners);
        return equalAllocations(keys, "PFT:ALL");
    }

    private List<SelectionAllocation> tierceAllocations(List<RaceRunnerResult> placings) {
        List<List<Integer>> slotOptions = orderedSlotOptions(placings, PLACE_SLOTS);
        if (slotOptions.size() < 3) {
            return List.of();
        }
        List<String> keys = tierceKeys(slotOptions.get(0), slotOptions.get(1), slotOptions.get(2));
        return equalAllocations(keys, "TIERCE");
    }

    private List<SelectionAllocation> trioAllocations(List<RaceRunnerResult> placings) {
        List<List<Integer>> slotOptions = orderedSlotOptions(placings, PLACE_SLOTS);
        if (slotOptions.size() < 3) {
            return List.of();
        }
        List<String> keys = trioKeys(slotOptions.get(0), slotOptions.get(1), slotOptions.get(2));
        return equalAllocations(keys, "TRIO");
    }

    private List<SelectionAllocation> quartetAllocations(List<RaceRunnerResult> placings) {
        List<List<Integer>> slotOptions = orderedSlotOptions(placings, 4);
        if (slotOptions.size() < 4) {
            return List.of();
        }
        List<String> keys = quartetKeys(
                slotOptions.get(0),
                slotOptions.get(1),
                slotOptions.get(2),
                slotOptions.get(3));
        return equalAllocations(keys, "QUARTET");
    }

    private List<SelectionAllocation> firstTwoAndTripleThirdPlaceForecastAllocations(List<Integer> firstGroup,
                                                                                     List<Integer> thirdGroup) {
        List<SelectionAllocation> selections = new ArrayList<>();
        String firstPair = pairKey(firstGroup.get(0), firstGroup.get(1));
        selections.add(new SelectionAllocation(firstPair, "PFT:FIRST", decimal("0.33333333"), decimal("0.33333333")));

        BigDecimal restWeight = decimal("0.07407407");
        for (String key : pairKeys(firstGroup, thirdGroup)) {
            selections.add(new SelectionAllocation(key, "PFT:REST", restWeight, restWeight));
        }
        for (String key : pairKeys(thirdGroup)) {
            selections.add(new SelectionAllocation(key, "PFT:REST", restWeight, restWeight));
        }
        return selections;
    }

    private List<SelectionAllocation> equalAllocations(List<String> selectionKeys, String groupKey) {
        if (selectionKeys == null || selectionKeys.isEmpty()) {
            return List.of();
        }
        BigDecimal weight = BigDecimal.ONE.divide(BigDecimal.valueOf(selectionKeys.size()), CALC_SCALE, RoundingMode.HALF_UP);
        return selectionKeys.stream()
                .map(key -> new SelectionAllocation(key, groupKey, weight, weight))
                .toList();
    }

    private List<SelectionAllocation> finalPayoutAllocations(BetPoolType poolType,
                                                            List<SelectionAllocation> theoreticalSelections,
                                                            Map<Integer, BigDecimal> selectionTotals) {
        Map<String, List<SelectionAllocation>> byGroup = theoreticalSelections.stream()
                .collect(Collectors.groupingBy(
                        SelectionAllocation::allocationGroup,
                        LinkedHashMap::new,
                        Collectors.toList()
                ));
        List<SelectionAllocation> payableSelections = new ArrayList<>();

        for (List<SelectionAllocation> groupSelections : byGroup.values()) {
            List<SelectionAllocation> backedSelections = groupSelections.stream()
                    .filter(selection -> winningUnits(poolType, selection.selectionKey(), selectionTotals).signum() > 0)
                    .toList();
            if (backedSelections.isEmpty()) {
                continue;
            }
            boolean hasUnbacked = backedSelections.size() != groupSelections.size();
            if (!hasUnbacked) {
                payableSelections.addAll(groupSelections);
                continue;
            }
            BigDecimal groupWeight = applicableGroupWeight(groupSelections);
            BigDecimal finalWeight = groupWeight.divide(BigDecimal.valueOf(backedSelections.size()), CALC_SCALE, RoundingMode.HALF_UP);
            for (SelectionAllocation backedSelection : backedSelections) {
                payableSelections.add(new SelectionAllocation(
                        backedSelection.selectionKey(),
                        backedSelection.allocationGroup(),
                        backedSelection.theoreticalAllocationWeight(),
                        finalWeight
                ));
            }
        }

        if (payableSelections.isEmpty()) {
            return List.of();
        }

        if (poolType == BetPoolType.PLACE && payableSelections.size() != theoreticalSelections.size()) {
            Map<String, List<SelectionAllocation>> payableGroups = payableSelections.stream()
                    .collect(Collectors.groupingBy(
                            SelectionAllocation::allocationGroup,
                            LinkedHashMap::new,
                            Collectors.toList()
                    ));
            BigDecimal groupWeight = BigDecimal.ONE.divide(BigDecimal.valueOf(payableGroups.size()), CALC_SCALE, RoundingMode.HALF_UP);
            List<SelectionAllocation> normalized = new ArrayList<>();
            for (List<SelectionAllocation> groupSelections : payableGroups.values()) {
                BigDecimal finalWeight = groupWeight.divide(BigDecimal.valueOf(groupSelections.size()), CALC_SCALE, RoundingMode.HALF_UP);
                for (SelectionAllocation selection : groupSelections) {
                    normalized.add(new SelectionAllocation(
                            selection.selectionKey(),
                            selection.allocationGroup(),
                            selection.theoreticalAllocationWeight(),
                            finalWeight
                    ));
                }
            }
            return normalized;
        }
        return payableSelections;
    }

    private List<SelectionAllocation> finalForecastPayoutAllocations(List<SelectionAllocation> theoreticalSelections,
                                                                     Map<Integer, BigDecimal> selectionTotals) {
        if (!isForecastFallbackChain(theoreticalSelections)) {
            return finalPayoutAllocations(BetPoolType.FORECAST, theoreticalSelections, selectionTotals);
        }
        for (SelectionAllocation selection : theoreticalSelections) {
            if (winningUnits(BetPoolType.FORECAST, selection.selectionKey(), selectionTotals).signum() > 0) {
                return List.of(new SelectionAllocation(
                        selection.selectionKey(),
                        selection.allocationGroup(),
                        selection.theoreticalAllocationWeight(),
                        BigDecimal.ONE.setScale(CALC_SCALE, RoundingMode.UNNECESSARY)
                ));
            }
        }
        return List.of();
    }

    private List<SelectionAllocation> forecastResultSelections(List<SelectionAllocation> theoreticalSelections,
                                                               Map<Integer, BigDecimal> selectionTotals) {
        if (!isForecastFallbackChain(theoreticalSelections)) {
            return theoreticalSelections;
        }
        List<SelectionAllocation> selections = new ArrayList<>();
        for (SelectionAllocation selection : theoreticalSelections) {
            selections.add(selection);
            if (winningUnits(BetPoolType.FORECAST, selection.selectionKey(), selectionTotals).signum() > 0) {
                break;
            }
        }
        return selections;
    }

    private boolean isForecastFallbackChain(List<SelectionAllocation> theoreticalSelections) {
        return theoreticalSelections.size() > 1
                && theoreticalSelections.get(0).theoreticalAllocationWeight().compareTo(BigDecimal.ONE) == 0
                && theoreticalSelections.stream()
                .skip(1)
                .allMatch(selection -> selection.theoreticalAllocationWeight().signum() == 0);
    }

    private List<SelectionAllocation> winResultSelections(List<SelectionAllocation> theoreticalSelections,
                                                          Map<Integer, BigDecimal> selectionTotals,
                                                          List<RaceRunnerResult> placings) {
        List<SelectionAllocation> selections = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        String firstSelectionKey = theoreticalSelections.get(0).selectionKey();
        BigDecimal firstWeight = theoreticalSelections.get(0).theoreticalAllocationWeight();
        for (Integer runner : topFinishers(placings, PLACE_SLOTS)) {
            String selectionKey = "WIN:" + runner;
            if (!seen.add(selectionKey)) {
                continue;
            }
            BigDecimal theoreticalWeight = selectionKey.equals(firstSelectionKey)
                    ? firstWeight
                    : BigDecimal.ZERO.setScale(CALC_SCALE, RoundingMode.UNNECESSARY);
            selections.add(new SelectionAllocation(selectionKey, "WIN", theoreticalWeight, theoreticalWeight));
            if (winningUnits(BetPoolType.WIN, selectionKey, selectionTotals).signum() > 0) {
                break;
            }
        }
        return selections;
    }

    private BigDecimal applicableGroupWeight(List<SelectionAllocation> groupSelections) {
        if (groupSelections.size() == 3 && sameWeight(groupSelections, decimal("0.33333333"))) {
            return BigDecimal.ONE.setScale(CALC_SCALE, RoundingMode.UNNECESSARY);
        }
        if (groupSelections.size() == 9 && sameWeight(groupSelections, decimal("0.07407407"))) {
            return decimal("0.66666667");
        }
        return groupSelections.stream()
                .map(SelectionAllocation::theoreticalAllocationWeight)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean sameWeight(List<SelectionAllocation> groupSelections, BigDecimal weight) {
        return groupSelections.stream()
                .allMatch(selection -> selection.theoreticalAllocationWeight().compareTo(weight) == 0);
    }

    private BigDecimal applyMinimumDividend(BigDecimal roundedDividend,
                                            BigDecimal rawDividend,
                                            BetPoolType poolType,
                                            DividendCalculator.MinimumDividendPolicy minimumDividendPolicy) {
        if (roundedDividend == null) {
            return BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
        }
        if (rawDividend == null || rawDividend.signum() <= 0 || minimumDividendPolicy == null || !minimumDividendPolicy.appliesTo(poolType)) {
            return roundedDividend;
        }
        BigDecimal minimum = minimumDividendPolicy.amount();
        if (minimum.signum() > 0 && roundedDividend.compareTo(minimum) < 0) {
            return minimum;
        }
        return roundedDividend;
    }

    private List<SelectionAllocation> finalWinPayoutAllocations(List<SelectionAllocation> theoreticalSelections,
                                                               Map<Integer, BigDecimal> selectionTotals,
                                                               List<RaceRunnerResult> placings) {
        if (theoreticalSelections.size() > 1) {
            return finalPayoutAllocations(BetPoolType.WIN, theoreticalSelections, selectionTotals);
        }
        List<Integer> fallbackRunners = topFinishers(placings, PLACE_SLOTS);
        for (Integer runner : fallbackRunners) {
            String selectionKey = "WIN:" + runner;
            if (winningUnits(BetPoolType.WIN, selectionKey, selectionTotals).signum() > 0) {
                return List.of(new SelectionAllocation(
                        selectionKey,
                        "WIN",
                        theoreticalSelections.isEmpty() ? BigDecimal.ZERO.setScale(CALC_SCALE, RoundingMode.UNNECESSARY)
                                : theoreticalSelections.get(0).theoreticalAllocationWeight(),
                        BigDecimal.ONE.setScale(CALC_SCALE, RoundingMode.UNNECESSARY)
                ));
            }
        }
        return List.of();
    }

    private List<PositionGroup> placeGroups(List<RaceRunnerResult> placings) {
        if (placings == null || placings.isEmpty()) {
            return List.of();
        }
        Map<Integer, List<Integer>> byPosition = placings.stream()
                .filter(result -> result.position() != null && result.position() >= 1 && result.position() <= PLACE_SLOTS)
                .collect(Collectors.groupingBy(
                        RaceRunnerResult::position,
                        LinkedHashMap::new,
                        Collectors.mapping(this::parseRunnerNumber, Collectors.toList())
                ));
        return byPosition.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new PositionGroup(entry.getKey(), entry.getValue().stream()
                        .filter(runner -> runner > 0)
                        .sorted()
                        .toList()))
                .filter(group -> !group.runners().isEmpty())
                .toList();
    }

    private List<Integer> runnersAtPosition(List<RaceRunnerResult> placings, int position) {
        if (placings == null || placings.isEmpty()) {
            return List.of();
        }
        return placings.stream()
                .filter(result -> result.position() != null && result.position() == position)
                .sorted(Comparator.comparing(this::parseRunnerNumber))
                .map(this::parseRunnerNumber)
                .filter(runner -> runner > 0)
                .toList();
    }

    private List<Integer> topFinishers(List<RaceRunnerResult> placings, int count) {
        if (placings == null || placings.isEmpty()) {
            return List.of();
        }
        return placings.stream()
                .filter(result -> result.position() != null && result.position() >= 1 && result.position() <= count)
                .sorted(Comparator.comparingInt(RaceRunnerResult::position)
                        .thenComparing(this::parseRunnerNumber))
                .map(this::parseRunnerNumber)
                .filter(runner -> runner > 0)
                .toList();
    }

    private List<String> pairKeys(List<Integer> runners) {
        List<String> keys = new ArrayList<>();
        for (int i = 0; i < runners.size(); i++) {
            for (int j = i + 1; j < runners.size(); j++) {
                keys.add(pairKey(runners.get(i), runners.get(j)));
            }
        }
        return keys;
    }

    private List<String> pairKeys(List<Integer> left, List<Integer> right) {
        List<String> keys = new ArrayList<>();
        for (Integer leftRunner : left) {
            for (Integer rightRunner : right) {
                keys.add(pairKey(leftRunner, rightRunner));
            }
        }
        return keys;
    }

    private List<String> forecastPairKeys(List<Integer> runners) {
        List<String> keys = new ArrayList<>();
        for (int i = 0; i < runners.size(); i++) {
            for (int j = i + 1; j < runners.size(); j++) {
                keys.add(forecastPairKey(runners.get(i), runners.get(j)));
            }
        }
        return keys;
    }

    private List<String> forecastPairKeys(List<Integer> left, List<Integer> right) {
        List<String> keys = new ArrayList<>();
        for (Integer leftRunner : left) {
            for (Integer rightRunner : right) {
                keys.add(forecastPairKey(leftRunner, rightRunner));
            }
        }
        return keys;
    }

    private List<List<Integer>> orderedSlotOptions(List<RaceRunnerResult> placings, int targetSlots) {
        List<PositionGroup> groups = tierceGroups(placings);
        List<List<Integer>> slotOptions = new ArrayList<>();
        int occupiedSlots = 0;
        for (PositionGroup group : groups) {
            int consumedSlots = Math.min(group.runners().size(), targetSlots - occupiedSlots);
            if (consumedSlots <= 0) {
                break;
            }
            for (int i = 0; i < consumedSlots; i++) {
                slotOptions.add(group.runners());
            }
            occupiedSlots += consumedSlots;
            if (occupiedSlots >= targetSlots) {
                break;
            }
        }
        return slotOptions;
    }

    private List<PositionGroup> tierceGroups(List<RaceRunnerResult> placings) {
        if (placings == null || placings.isEmpty()) {
            return List.of();
        }
        Map<Integer, List<Integer>> byPosition = placings.stream()
                .filter(result -> result.position() != null && result.position() >= 1)
                .collect(Collectors.groupingBy(
                        RaceRunnerResult::position,
                        LinkedHashMap::new,
                        Collectors.mapping(this::parseRunnerNumber, Collectors.toList())
                ));
        return byPosition.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new PositionGroup(entry.getKey(), entry.getValue().stream()
                        .filter(runner -> runner > 0)
                        .sorted()
                        .toList()))
                .filter(group -> !group.runners().isEmpty())
                .toList();
    }

    private List<String> tierceKeys(List<Integer> firstSlot, List<Integer> secondSlot, List<Integer> thirdSlot) {
        if (firstSlot.equals(secondSlot) && secondSlot.equals(thirdSlot)) {
            return tiercePermutations(firstSlot);
        }
        if (firstSlot.equals(secondSlot)) {
            return tierceKeysForFirstTwoDeadHeat(firstSlot, thirdSlot);
        }
        if (secondSlot.equals(thirdSlot)) {
            return tierceKeysForSecondThirdDeadHeat(firstSlot, secondSlot);
        }

        List<String> keys = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (Integer first : firstSlot) {
            for (Integer second : secondSlot) {
                if (second.equals(first)) {
                    continue;
                }
                for (Integer third : thirdSlot) {
                    if (third.equals(first) || third.equals(second)) {
                        continue;
                    }
                    addTierceKeyIfDistinct(keys, seen, first, second, third);
                }
            }
        }
        return keys;
    }

    private List<String> trioKeys(List<Integer> firstSlot, List<Integer> secondSlot, List<Integer> thirdSlot) {
        List<String> keys = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (Integer first : firstSlot) {
            for (Integer second : secondSlot) {
                if (second.equals(first)) {
                    continue;
                }
                for (Integer third : thirdSlot) {
                    if (third.equals(first) || third.equals(second)) {
                        continue;
                    }
                    String key = trioKey(first, second, third);
                    if (seen.add(key)) {
                        keys.add(key);
                    }
                }
            }
        }
        return keys;
    }

    private List<String> quartetKeys(List<Integer> firstSlot,
                                     List<Integer> secondSlot,
                                     List<Integer> thirdSlot,
                                     List<Integer> fourthSlot) {
        List<String> keys = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (Integer first : firstSlot) {
            for (Integer second : secondSlot) {
                for (Integer third : thirdSlot) {
                    for (Integer fourth : fourthSlot) {
                        addQuartetKeyIfDistinct(keys, seen, first, second, third, fourth);
                    }
                }
            }
        }
        return keys;
    }

    private List<String> tierceKeysForFirstTwoDeadHeat(List<Integer> deadHeatRunners, List<Integer> thirdSlot) {
        List<String> keys = new ArrayList<>();
        for (int i = 0; i < deadHeatRunners.size(); i++) {
            for (int j = i + 1; j < deadHeatRunners.size(); j++) {
                for (Integer third : thirdSlot) {
                    if (third.equals(deadHeatRunners.get(i)) || third.equals(deadHeatRunners.get(j))) {
                        continue;
                    }
                    addTierceKeyIfDistinct(keys, deadHeatRunners.get(i), deadHeatRunners.get(j), third);
                    addTierceKeyIfDistinct(keys, deadHeatRunners.get(j), deadHeatRunners.get(i), third);
                }
            }
        }
        return keys;
    }

    private List<String> tierceKeysForSecondThirdDeadHeat(List<Integer> firstSlot, List<Integer> deadHeatRunners) {
        List<String> keys = new ArrayList<>();
        for (Integer first : firstSlot) {
            for (int i = 0; i < deadHeatRunners.size(); i++) {
                for (int j = i + 1; j < deadHeatRunners.size(); j++) {
                    if (first.equals(deadHeatRunners.get(i)) || first.equals(deadHeatRunners.get(j))) {
                        continue;
                    }
                    addTierceKeyIfDistinct(keys, first, deadHeatRunners.get(i), deadHeatRunners.get(j));
                    addTierceKeyIfDistinct(keys, first, deadHeatRunners.get(j), deadHeatRunners.get(i));
                }
            }
        }
        return keys;
    }

    private List<String> tiercePermutations(List<Integer> runners) {
        List<String> keys = new ArrayList<>();
        for (Integer first : runners) {
            for (Integer second : runners) {
                if (second.equals(first)) {
                    continue;
                }
                for (Integer third : runners) {
                    if (third.equals(first) || third.equals(second)) {
                        continue;
                    }
                    addTierceKeyIfDistinct(keys, first, second, third);
                }
            }
        }
        return keys;
    }

    private void addTierceKeyIfDistinct(List<String> keys, Integer first, Integer second, Integer third) {
        addTierceKeyIfDistinct(keys, new LinkedHashSet<>(), first, second, third);
    }

    private void addTierceKeyIfDistinct(List<String> keys,
                                        Set<String> seen,
                                        Integer first,
                                        Integer second,
                                        Integer third) {
        if (new LinkedHashSet<>(List.of(first, second, third)).size() != 3) {
            return;
        }
        String key = "TIERCE:" + first + "-" + second + "-" + third;
        if (seen.add(key)) {
            keys.add(key);
        }
    }

    private void addQuartetKeyIfDistinct(List<String> keys,
                                         Set<String> seen,
                                         Integer first,
                                         Integer second,
                                         Integer third,
                                         Integer fourth) {
        if (new LinkedHashSet<>(List.of(first, second, third, fourth)).size() != 4) {
            return;
        }
        String key = "QUARTET:" + first + "-" + second + "-" + third + "-" + fourth;
        if (seen.add(key)) {
            keys.add(key);
        }
    }

    private String pairKey(int left, int right) {
        return "PLACE_FORECAST:" + Math.min(left, right) + "," + Math.max(left, right);
    }

    private String forecastPairKey(int left, int right) {
        return "FORECAST:" + Math.min(left, right) + "," + Math.max(left, right);
    }

    private String trioKey(int first, int second, int third) {
        return "TRIO:" + java.util.stream.Stream.of(first, second, third)
                .sorted()
                .map(String::valueOf)
                .collect(Collectors.joining(","));
    }

    private BigDecimal winningUnits(BetPoolType poolType,
                                    String selectionKey,
                                    Map<Integer, BigDecimal> selectionTotals) {
        return winnerIndexes(poolType, selectionKey).stream()
                .map(selectionTotals::get)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Set<Integer> winnerIndexes(BetPoolType poolType, String canonicalSelectionKey) {
        Set<Integer> indexes = new LinkedHashSet<>();
        indexes.add(selectionKeyIndex(canonicalSelectionKey));

        String suffix = suffix(canonicalSelectionKey);
        if (suffix.chars().allMatch(Character::isDigit)) {
            indexes.add(Integer.parseInt(suffix));
        }

        String legacyDisplay = suffix.replace(',', '-');
        indexes.add(selectionKeyIndex(legacyDisplay));
        BetTypeDefinition legacyType = legacyType(poolType);
        if (legacyType != null) {
            indexes.add(encodedSelectionIndex(legacyType, SelectionFormat.SIMPLE, legacyDisplay));
            if (poolType == BetPoolType.FORECAST && legacyDisplay.contains("-")) {
                List<String> parts = List.of(legacyDisplay.split("-"));
                if (parts.size() == 2) {
                    indexes.add(encodedSelectionIndex(legacyType, SelectionFormat.SIMPLE, parts.get(1) + "-" + parts.get(0)));
                }
            }
        }
        return indexes.stream()
                .filter(index -> index > 0)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private String suffix(String canonicalSelectionKey) {
        if (canonicalSelectionKey == null) {
            return "";
        }
        int separator = canonicalSelectionKey.indexOf(':');
        return separator >= 0 && separator < canonicalSelectionKey.length() - 1
                ? canonicalSelectionKey.substring(separator + 1)
                : canonicalSelectionKey;
    }

    private BetTypeDefinition legacyType(BetPoolType poolType) {
        return switch (poolType) {
            case FORECAST -> BetTypeDefinition.FCT;
            case PLACE_FORECAST -> BetTypeDefinition.PFT;
            case TIERCE -> BetTypeDefinition.TCE;
            case TRIO -> BetTypeDefinition.TRI;
            default -> null;
        };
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

    private int parseRunnerNumber(RaceRunnerResult result) {
        if (result == null || result.runnerNumber() == null) {
            return -1;
        }
        try {
            return Integer.parseInt(result.runnerNumber());
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    private BigDecimal decimal(String value) {
        return new BigDecimal(value);
    }

    record Payout(Map<Integer, BigDecimal> dividends,
                  BigDecimal carryForward,
                  boolean voidRefund,
                  List<DividendDeclarationLine> resultRows) {

        private Payout(Map<Integer, BigDecimal> dividends,
                       BigDecimal carryForward,
                       boolean voidRefund) {
            this(dividends, carryForward, voidRefund, List.of());
        }

        static Payout voidRefundOutcome(List<DividendDeclarationLine> resultRows) {
            return new Payout(Map.of(), BigDecimal.ZERO, true, resultRows);
        }
    }

    private record SelectionAllocation(String selectionKey,
                                       String allocationGroup,
                                       BigDecimal theoreticalAllocationWeight,
                                       BigDecimal finalPayoutAllocationWeight) {
    }

    private record PositionGroup(int position,
                                 List<Integer> runners) {
    }
}
