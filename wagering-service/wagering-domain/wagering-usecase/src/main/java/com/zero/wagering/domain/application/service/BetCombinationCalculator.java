package com.zero.wagering.domain.application.service;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.CombinationUtils;
import com.zero.common.domain.bets.SelectionFormat;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Calculates combination counts for a bet selection based on masks and formats.
 */
public class BetCombinationCalculator {

    private static final Map<BetPoolType, Integer> POOL_REQUIRED_SELECTIONS = Map.of(
            BetPoolType.WIN, 1,
            BetPoolType.PLACE, 1,
            BetPoolType.FORECAST, 2,
            BetPoolType.PLACE_FORECAST, 2,
            BetPoolType.TIERCE, 3,
            BetPoolType.TRIO, 3,
            BetPoolType.QUARTET, 4,
            BetPoolType.QUADRO, 4,
            BetPoolType.TRIPLE_TRIO, 3,
            BetPoolType.ROLL_WIN, 1
    );
    private static final Set<BetPoolType> ORDERED_POOLS = EnumSet.of(BetPoolType.TIERCE, BetPoolType.QUARTET);

    public int calculate(BetSelectionCommand selection) {
        int required = POOL_REQUIRED_SELECTIONS.getOrDefault(selection.poolType(), 1);
        List<List<Integer>> positional = selection.placeMasks().stream()
                .map(BetCombinationCalculator::decodeMask)
                .filter(list -> !list.isEmpty())
                .collect(Collectors.toList());
        if (positional.isEmpty()) {
            return 1;
        }
        if (required <= 1) {
            return Math.max(1, countDistinctSelections(positional));
        }
        boolean orderMatters = ORDERED_POOLS.contains(selection.poolType());
        SelectionFormat format = selection.selectionFormat();
        if (format == SelectionFormat.BOX || format == SelectionFormat.SYSTEM) {
            List<Integer> numbers = positional.stream()
                    .flatMap(List::stream)
                    .distinct()
                    .sorted()
                    .toList();
            if (numbers.size() < required) {
                return 1;
            }
            BigInteger value = orderMatters
                    ? CombinationUtils.nPk(numbers.size(), required)
                    : CombinationUtils.nCk(numbers.size(), required);
            return toInt(value);
        }
        if (format == SelectionFormat.SIMPLE) {
            return 1;
        }
        List<List<Integer>> limited = positional.size() > required
                ? positional.subList(0, required)
                : positional;
        return countFromPositions(limited, orderMatters);
    }

    private static int countDistinctSelections(List<List<Integer>> positional) {
        return (int) positional.stream()
                .flatMap(List::stream)
                .distinct()
                .count();
    }

    private static int countFromPositions(List<List<Integer>> positions, boolean orderMatters) {
        if (positions.isEmpty()) {
            return 0;
        }
        List<List<Integer>> normalized = positions.stream()
                .map(pos -> pos.stream().distinct().sorted().toList())
                .toList();
        if (orderMatters) {
            return toInt(countOrdered(normalized, 0, 0L));
        }
        Set<Long> uniqueCombinations = new HashSet<>();
        countUnordered(normalized, 0, 0L, uniqueCombinations);
        return uniqueCombinations.size();
    }

    private static long countOrdered(List<List<Integer>> positions, int depth, long usedMask) {
        if (depth == positions.size()) {
            return 1;
        }
        long count = 0;
        for (int horse : positions.get(depth)) {
            long bit = bitOf(horse);
            if ((usedMask & bit) != 0L) {
                continue;
            }
            count += countOrdered(positions, depth + 1, usedMask | bit);
            if (count >= Integer.MAX_VALUE) {
                return Integer.MAX_VALUE;
            }
        }
        return count;
    }

    private static void countUnordered(List<List<Integer>> positions, int depth, long usedMask, Set<Long> uniqueCombinations) {
        if (depth == positions.size()) {
            uniqueCombinations.add(usedMask);
            return;
        }
        for (int horse : positions.get(depth)) {
            long bit = bitOf(horse);
            if ((usedMask & bit) != 0L) {
                continue;
            }
            countUnordered(positions, depth + 1, usedMask | bit, uniqueCombinations);
        }
    }

    private static List<Integer> decodeMask(long mask) {
        if (mask == 0L) {
            return List.of();
        }
        List<Integer> horses = new ArrayList<>();
        long remaining = mask;
        int bit = 0;
        while (remaining != 0L) {
            if ((remaining & 1L) == 1L) {
                horses.add(bit + 1);
            }
            bit++;
            remaining >>>= 1;
        }
        return horses;
    }

    private static long bitOf(int horse) {
        return 1L << (horse - 1);
    }

    private static int toInt(long value) {
        return value > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) value;
    }

    private static int toInt(BigInteger value) {
        if (value.compareTo(BigInteger.valueOf(Integer.MAX_VALUE)) > 0) {
            return Integer.MAX_VALUE;
        }
        return value.intValue();
    }
}
