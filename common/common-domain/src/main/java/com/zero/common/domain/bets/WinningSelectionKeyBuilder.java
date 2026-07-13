package com.zero.common.domain.bets;

import com.zero.common.domain.events.race.RaceRunnerResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Builds canonical winning selection keys from official race placings.
 */
public final class WinningSelectionKeyBuilder {

    private static final int DEFAULT_PLACE_SLOTS = 3;

    private WinningSelectionKeyBuilder() {
    }

    public static List<String> winningKeys(BetPoolType poolType, List<RaceRunnerResult> placings) {
        Objects.requireNonNull(poolType, "poolType");
        List<Integer> topFour = topFinishers(placings, 4);
        return switch (poolType) {
            case WIN -> finishersAtPosition(placings, 1).stream()
                    .map(runner -> "WIN:" + runner)
                    .toList();
            case PLACE -> placeKeysFromPlacings(placings);
            case FORECAST -> topFour.size() < 2 ? List.of() : List.of(unorderedKey("FORECAST", topFour.subList(0, 2)));
            case PLACE_FORECAST -> placeForecastKeysFromPlacings(placings);
            case TIERCE -> topFour.size() < 3 ? List.of() : List.of(orderedKey("TIERCE", topFour.subList(0, 3)));
            case TRIO -> topFour.size() < 3 ? List.of() : List.of(unorderedKey("TRIO", topFour.subList(0, 3)));
            case QUARTET -> topFour.size() < 4 ? List.of() : List.of(orderedKey("QUARTET", topFour.subList(0, 4)));
            case QUADRO -> topFour.size() < 4 ? List.of() : List.of(unorderedKey("QUADRO", topFour.subList(0, 4)));
            case TRIPLE_TRIO, ROLL_WIN -> List.of();
        };
    }

    private static List<String> placeKeys(List<Integer> topFour) {
        return topFour.stream()
                .limit(DEFAULT_PLACE_SLOTS)
                .map(runner -> "PLACE:" + runner)
                .toList();
    }

    private static List<String> placeKeysFromPlacings(List<RaceRunnerResult> placings) {
        return placeRunnerNumbers(placings).stream()
                .map(runner -> "PLACE:" + runner)
                .toList();
    }

    private static List<Integer> finishersAtPosition(List<RaceRunnerResult> placings, int position) {
        if (placings == null || placings.isEmpty()) {
            return List.of();
        }
        return placings.stream()
                .filter(result -> result.position() != null && result.position() == position)
                .sorted(Comparator.comparing(WinningSelectionKeyBuilder::parseRunnerNumber))
                .map(WinningSelectionKeyBuilder::parseRunnerNumber)
                .filter(runner -> runner > 0)
                .toList();
    }

    private static List<String> placeForecastKeys(List<Integer> topFour) {
        if (topFour.size() < DEFAULT_PLACE_SLOTS) {
            return List.of();
        }
        List<Integer> topThree = topFour.subList(0, DEFAULT_PLACE_SLOTS);
        List<String> keys = new ArrayList<>();
        keys.add(unorderedKey("PLACE_FORECAST", List.of(topThree.get(0), topThree.get(1))));
        keys.add(unorderedKey("PLACE_FORECAST", List.of(topThree.get(0), topThree.get(2))));
        keys.add(unorderedKey("PLACE_FORECAST", List.of(topThree.get(1), topThree.get(2))));
        return keys;
    }

    private static List<String> placeForecastKeysFromPlacings(List<RaceRunnerResult> placings) {
        List<Integer> runners = placeRunnerNumbers(placings);
        if (runners.size() < 2) {
            return List.of();
        }
        List<String> keys = new ArrayList<>();
        for (int i = 0; i < runners.size(); i++) {
            for (int j = i + 1; j < runners.size(); j++) {
                keys.add(unorderedKey("PLACE_FORECAST", List.of(runners.get(i), runners.get(j))));
            }
        }
        return keys;
    }

    private static List<Integer> placeRunnerNumbers(List<RaceRunnerResult> placings) {
        if (placings == null || placings.isEmpty()) {
            return List.of();
        }
        return placings.stream()
                .filter(result -> result.position() != null && result.position() >= 1 && result.position() <= DEFAULT_PLACE_SLOTS)
                .sorted(Comparator.comparingInt(RaceRunnerResult::position)
                        .thenComparing(WinningSelectionKeyBuilder::parseRunnerNumber))
                .map(WinningSelectionKeyBuilder::parseRunnerNumber)
                .filter(runner -> runner > 0)
                .toList();
    }

    private static List<Integer> topFinishers(List<RaceRunnerResult> placings, int count) {
        if (placings == null || placings.isEmpty()) {
            return List.of();
        }
        return placings.stream()
                .filter(result -> result.position() != null && result.position() >= 1 && result.position() <= count)
                .sorted(Comparator.comparingInt(RaceRunnerResult::position))
                .map(WinningSelectionKeyBuilder::parseRunnerNumber)
                .filter(runner -> runner > 0)
                .limit(count)
                .toList();
    }

    private static int parseRunnerNumber(RaceRunnerResult result) {
        if (result == null || result.runnerNumber() == null) {
            return -1;
        }
        try {
            return Integer.parseInt(result.runnerNumber());
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    private static String unorderedKey(String prefix, List<Integer> runners) {
        return prefix + ":" + runners.stream()
                .sorted()
                .map(String::valueOf)
                .collect(Collectors.joining(","));
    }

    private static String orderedKey(String prefix, List<Integer> runners) {
        return prefix + ":" + runners.stream()
                .map(String::valueOf)
                .collect(Collectors.joining("-"));
    }
}
