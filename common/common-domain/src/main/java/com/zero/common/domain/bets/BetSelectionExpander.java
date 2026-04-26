package com.zero.common.domain.bets;

import com.zero.common.domain.BetSelection;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Expands compact selection masks into canonical business keys used by pool
 * investment totals and settlement matching.
 */
public final class BetSelectionExpander {

    private BetSelectionExpander() {
    }

    public static List<ExpandedSelection> expand(BetSelection selection) {
        Objects.requireNonNull(selection, "selection");
        return switch (selection.poolType()) {
            case WIN, PLACE -> expandSingleRunner(selection);
            case FORECAST, PLACE_FORECAST -> expandUnordered(selection, 2);
            case TRIO -> expandUnordered(selection, 3);
            case QUADRO -> expandUnordered(selection, 4);
            case TIERCE -> expandOrdered(selection, 3);
            case QUARTET -> expandOrdered(selection, 4);
            case TRIPLE_TRIO -> expandTripleTrio(selection);
            case ROLL_WIN -> expandRollWin(selection);
        };
    }

    private static List<ExpandedSelection> expandSingleRunner(BetSelection selection) {
        return decodeDistinct(union(selection.placeMasks())).stream()
                .map(runner -> expanded(selection.poolType().name() + ":" + runner, List.of(maskOf(runner)), false))
                .toList();
    }

    private static List<ExpandedSelection> expandUnordered(BetSelection selection, int required) {
        List<Integer> fixed = fixedSelections(selection);
        List<Integer> candidates = candidateSelections(selection, fixed);
        if (fixed.size() > required) {
            return List.of();
        }
        List<List<Integer>> suffixes = combinations(candidates, required - fixed.size());
        return suffixes.stream()
                .map(suffix -> {
                    List<Integer> runners = new ArrayList<>(fixed);
                    runners.addAll(suffix);
                    runners = normalizeUnordered(runners);
                    return expanded(unorderedKey(selection.poolType().name(), runners), masksFor(runners), false);
                })
                .distinct()
                .toList();
    }

    private static List<ExpandedSelection> expandOrdered(BetSelection selection, int positions) {
        List<List<Integer>> positionChoices = orderedPositionChoices(selection, positions);
        List<List<Integer>> sequences = new ArrayList<>();
        orderedDfs(positionChoices, 0, new ArrayList<>(), sequences);
        return sequences.stream()
                .map(sequence -> expanded(orderedKey(selection.poolType().name(), sequence), masksFor(sequence), true))
                .distinct()
                .toList();
    }

    private static List<ExpandedSelection> expandTripleTrio(BetSelection selection) {
        List<Long> masks = selection.placeMasks();
        if (masks.size() < 3) {
            return List.of();
        }
        List<List<List<Integer>>> legOptions = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            legOptions.add(combinations(decodeDistinct(masks.get(i)), 3));
        }
        List<List<List<Integer>>> sequences = new ArrayList<>();
        legDfs(legOptions, 0, new ArrayList<>(), sequences);
        return sequences.stream()
                .map(legs -> {
                    String key = "TRIPLE_TRIO:" + legs.stream()
                            .map(BetSelectionExpander::unorderedPart)
                            .collect(java.util.stream.Collectors.joining("/"));
                    List<Long> expandedMasks = legs.stream()
                            .map(BetSelectionExpander::unionOfRunners)
                            .toList();
                    return expanded(key, expandedMasks, false);
                })
                .distinct()
                .toList();
    }

    private static List<ExpandedSelection> expandRollWin(BetSelection selection) {
        List<List<Integer>> legChoices = selection.placeMasks().stream()
                .map(BetSelectionExpander::decodeDistinct)
                .filter(list -> !list.isEmpty())
                .toList();
        List<List<Integer>> sequences = new ArrayList<>();
        legSequenceDfs(legChoices, 0, new ArrayList<>(), sequences);
        return sequences.stream()
                .map(sequence -> {
                    StringBuilder key = new StringBuilder("ROLL_WIN:");
                    for (int i = 0; i < sequence.size(); i++) {
                        if (i > 0) {
                            key.append('/');
                        }
                        key.append('L').append(i + 1).append(':').append(sequence.get(i));
                    }
                    return expanded(key.toString(), masksFor(sequence), true);
                })
                .distinct()
                .toList();
    }

    private static List<Integer> fixedSelections(BetSelection selection) {
        return switch (selection.selectionFormat()) {
            case BANKER -> decodeDistinct(selection.placeMasks().getFirst());
            case DOUBLE_BANKER -> selection.placeMasks().size() < 2
                    ? List.of()
                    : normalizeUnordered(List.of(firstRunner(selection.placeMasks().get(0)), firstRunner(selection.placeMasks().get(1))));
            default -> List.of();
        };
    }

    private static List<Integer> candidateSelections(BetSelection selection, List<Integer> fixed) {
        List<Long> masks = selection.placeMasks();
        long candidateMask = switch (selection.selectionFormat()) {
            case BANKER -> masks.size() > 1 ? masks.get(1) : 0L;
            case DOUBLE_BANKER -> masks.size() > 2 ? masks.get(2) : 0L;
            default -> union(masks);
        };
        return decodeDistinct(candidateMask).stream()
                .filter(runner -> !fixed.contains(runner))
                .toList();
    }

    private static List<List<Integer>> orderedPositionChoices(BetSelection selection, int positions) {
        List<Long> masks = selection.placeMasks();
        return switch (selection.selectionFormat()) {
            case BOX -> {
                List<Integer> runners = decodeDistinct(union(masks));
                List<List<Integer>> repeated = new ArrayList<>();
                for (int i = 0; i < positions; i++) {
                    repeated.add(runners);
                }
                yield repeated;
            }
            case BANKER -> {
                List<List<Integer>> choices = new ArrayList<>();
                choices.add(decodeDistinct(masks.getFirst()));
                List<Integer> rovers = masks.size() > 1 ? decodeDistinct(masks.get(1)) : List.of();
                for (int i = 1; i < positions; i++) {
                    choices.add(rovers);
                }
                yield choices;
            }
            case DOUBLE_BANKER -> {
                List<List<Integer>> choices = new ArrayList<>();
                choices.add(masks.isEmpty() ? List.of() : decodeDistinct(masks.get(0)));
                choices.add(masks.size() < 2 ? List.of() : decodeDistinct(masks.get(1)));
                List<Integer> rovers = masks.size() > 2 ? decodeDistinct(masks.get(2)) : List.of();
                for (int i = 2; i < positions; i++) {
                    choices.add(rovers);
                }
                yield choices;
            }
            default -> {
                List<List<Integer>> choices = new ArrayList<>();
                for (int i = 0; i < positions; i++) {
                    choices.add(i < masks.size() ? decodeDistinct(masks.get(i)) : List.of());
                }
                yield choices;
            }
        };
    }

    private static void orderedDfs(List<List<Integer>> choices,
                                   int depth,
                                   List<Integer> current,
                                   List<List<Integer>> results) {
        if (depth == choices.size()) {
            results.add(List.copyOf(current));
            return;
        }
        for (int runner : choices.get(depth)) {
            if (current.contains(runner)) {
                continue;
            }
            current.add(runner);
            orderedDfs(choices, depth + 1, current, results);
            current.remove(current.size() - 1);
        }
    }

    private static void legSequenceDfs(List<List<Integer>> choices,
                                       int depth,
                                       List<Integer> current,
                                       List<List<Integer>> results) {
        if (depth == choices.size()) {
            results.add(List.copyOf(current));
            return;
        }
        for (int runner : choices.get(depth)) {
            current.add(runner);
            legSequenceDfs(choices, depth + 1, current, results);
            current.remove(current.size() - 1);
        }
    }

    private static void legDfs(List<List<List<Integer>>> legOptions,
                               int depth,
                               List<List<Integer>> current,
                               List<List<List<Integer>>> results) {
        if (depth == legOptions.size()) {
            results.add(List.copyOf(current));
            return;
        }
        for (List<Integer> option : legOptions.get(depth)) {
            current.add(option);
            legDfs(legOptions, depth + 1, current, results);
            current.remove(current.size() - 1);
        }
    }

    private static List<List<Integer>> combinations(List<Integer> runners, int required) {
        if (required < 0 || runners.size() < required) {
            return List.of();
        }
        List<Integer> sorted = normalizeUnordered(runners);
        List<List<Integer>> results = new ArrayList<>();
        combinationDfs(sorted, required, 0, new ArrayList<>(), results);
        return results;
    }

    private static void combinationDfs(List<Integer> runners,
                                       int required,
                                       int start,
                                       List<Integer> current,
                                       List<List<Integer>> results) {
        if (current.size() == required) {
            results.add(List.copyOf(current));
            return;
        }
        for (int i = start; i < runners.size(); i++) {
            current.add(runners.get(i));
            combinationDfs(runners, required, i + 1, current, results);
            current.remove(current.size() - 1);
        }
    }

    private static ExpandedSelection expanded(String key, List<Long> masks, boolean ordered) {
        return new ExpandedSelection(key.toUpperCase(Locale.ROOT), masks, ordered);
    }

    private static String unorderedKey(String prefix, List<Integer> runners) {
        return prefix + ":" + unorderedPart(runners);
    }

    private static String orderedKey(String prefix, List<Integer> runners) {
        return prefix + ":" + runners.stream().map(String::valueOf)
                .collect(java.util.stream.Collectors.joining("-"));
    }

    private static String unorderedPart(List<Integer> runners) {
        return normalizeUnordered(runners).stream().map(String::valueOf)
                .collect(java.util.stream.Collectors.joining(","));
    }

    private static List<Integer> normalizeUnordered(List<Integer> runners) {
        return runners.stream().distinct().sorted(Comparator.naturalOrder()).toList();
    }

    private static List<Long> masksFor(List<Integer> runners) {
        return runners.stream().map(BetSelectionExpander::maskOf).toList();
    }

    private static long unionOfRunners(List<Integer> runners) {
        long mask = 0L;
        for (int runner : runners) {
            mask |= maskOf(runner);
        }
        return mask;
    }

    private static long union(List<Long> masks) {
        long result = 0L;
        for (Long mask : masks) {
            if (mask != null) {
                result |= mask;
            }
        }
        return result;
    }

    private static List<Integer> decodeDistinct(long mask) {
        List<Integer> runners = new ArrayList<>();
        long remaining = mask;
        int bit = 0;
        while (remaining != 0L) {
            if ((remaining & 1L) == 1L) {
                runners.add(bit + 1);
            }
            bit++;
            remaining >>>= 1;
        }
        return runners.stream().distinct().sorted().toList();
    }

    private static int firstRunner(long mask) {
        List<Integer> runners = decodeDistinct(mask);
        return runners.isEmpty() ? -1 : runners.getFirst();
    }

    private static long maskOf(int runner) {
        return 1L << (runner - 1);
    }
}
