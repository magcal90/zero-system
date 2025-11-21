package com.zero.common.domain.bets;

import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static com.zero.common.domain.bets.BetCombinationGenerator.expandFromPositions;
import static com.zero.common.domain.bets.BetCombinationGenerator.expandFromSingleSet;
import static org.junit.jupiter.api.Assertions.*;

class BetCombinationGeneratorTest {

    @Test
    void combination_singleSet_basic() {
        List<Integer> nums = List.of(1,2,3,4);
        int k = 3;

        var combos = expandFromSingleSet(nums, k, ExpansionMode.COMBINATION);
        // Expect 4 choose 3 = 4
        assertEquals(BigInteger.valueOf(4), CombinationUtils.nCk(nums.size(), k));
        assertEquals(4, combos.size());

        // Canonical & unique
        var unique = combos.stream().map(Object::toString).collect(Collectors.toSet());
        assertEquals(combos.size(), unique.size());
        combos.forEach(tuple -> {
            assertEquals(3, tuple.size());
            assertTrue(isSorted(tuple));
            assertTrue(allDistinct(tuple));
        });

        // Expected content
        assertTrue(combos.contains(List.of(1,2,3)));
        assertTrue(combos.contains(List.of(1,2,4)));
        assertTrue(combos.contains(List.of(1,3,4)));
        assertTrue(combos.contains(List.of(2,3,4)));
    }

    @Test
    void permutation_singleSet_basic() {
        List<Integer> nums = List.of(1,2,3,4);
        int k = 3;

        var perms = expandFromSingleSet(nums, k, ExpansionMode.PERMUTATION);
        // Expect 4 permute 3 = 24
        assertEquals(BigInteger.valueOf(24), CombinationUtils.nPk(nums.size(), k));
        assertEquals(24, perms.size());

        // Distinct tuples & no repeats inside a tuple
        var unique = perms.stream().map(Object::toString).collect(Collectors.toSet());
        assertEquals(perms.size(), unique.size());
        perms.forEach(tuple -> {
            assertEquals(3, tuple.size());
            assertTrue(allDistinct(tuple));
        });

        // Check that reverse is considered distinct (1,2,3) != (3,2,1)
        assertTrue(perms.contains(List.of(1,2,3)));
        assertTrue(perms.contains(List.of(3,2,1)));
        assertNotEquals(List.of(1,2,3), List.of(3,2,1));
    }

    @Test
    void perPosition_orderMatters_true_behavesLikePositionalPermutation() {
        // P1={1,2}, P2={2,3}, P3={3,4}
        // Note: no repeats across positions; mask prunes invalids (e.g., cannot reuse 2 or 3).
        List<List<Integer>> positions = List.of(
                List.of(1,2),
                List.of(2,3),
                List.of(3,4)
        );
        var tuples = expandFromPositions(positions, true);

        // Validate no repeats inside a tuple
        tuples.forEach(t -> assertTrue(allDistinct(t)));

        // Spot check a few valid/invalid
        assertTrue(tuples.contains(List.of(1,2,3))); // 1 from P1, 2 from P2, 3 from P3
        assertTrue(tuples.contains(List.of(1,2,4)));
        assertFalse(tuples.contains(List.of(2,2,3))); // repeat 2
        assertFalse(tuples.contains(List.of(1,3,3))); // repeat 3
    }

    @Test
    void perPosition_orderMatters_false_canonicalizesAndDedupes() {
        // Even if front-end provided per-position sets, unordered pools should collapse
        List<List<Integer>> positions = List.of(
                List.of(1,2),
                List.of(2,3),
                List.of(3,4)
        );
        var unordered = expandFromPositions(positions, false);

        // All tuples are canonical (sorted) and unique
        Set<String> set = unordered.stream().map(Object::toString).collect(Collectors.toSet());
        assertEquals(unordered.size(), set.size());
        unordered.forEach(tuple -> assertTrue(isSorted(tuple)));
    }

    private static boolean isSorted(List<Integer> xs) {
        for (int i = 1; i < xs.size(); i++) {
            if (xs.get(i-1) > xs.get(i)) return false;
        }
        return true;
    }

    private static boolean allDistinct(List<Integer> xs) {
        return xs.size() == xs.stream().distinct().count();
    }
}
