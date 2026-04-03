package com.zero.common.domain.bets;

import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static com.zero.common.domain.bets.BetCombinationGenerator.expandFromPositions;
import static com.zero.common.domain.bets.BetCombinationGenerator.expandFromSingleSet;
import static org.assertj.core.api.Assertions.assertThat;

class BetCombinationGeneratorTest {

    @Test
    void combination_singleSet_basic() {
        List<Integer> nums = List.of(1,2,3,4);
        int k = 3;

        var combos = expandFromSingleSet(nums, k, ExpansionMode.COMBINATION);
        // Expect 4 choose 3 = 4
        assertThat(CombinationUtils.nCk(nums.size(), k)).isEqualTo(BigInteger.valueOf(4));
        assertThat(combos.size()).isEqualTo(4);

        // Canonical & unique
        var unique = combos.stream().map(Object::toString).collect(Collectors.toSet());
        assertThat(unique.size()).isEqualTo(combos.size());
        combos.forEach(tuple -> {
            assertThat(tuple.size()).isEqualTo(3);
            assertThat(isSorted(tuple)).isTrue();
            assertThat(allDistinct(tuple)).isTrue();
        });

        // Expected content
        assertThat(combos.contains(List.of(1, 2, 3))).isTrue();
        assertThat(combos.contains(List.of(1, 2, 4))).isTrue();
        assertThat(combos.contains(List.of(1, 3, 4))).isTrue();
        assertThat(combos.contains(List.of(2, 3, 4))).isTrue();
    }

    @Test
    void permutation_singleSet_basic() {
        List<Integer> nums = List.of(1,2,3,4);
        int k = 3;

        var perms = expandFromSingleSet(nums, k, ExpansionMode.PERMUTATION);
        // Expect 4 permute 3 = 24
        assertThat(CombinationUtils.nPk(nums.size(), k)).isEqualTo(BigInteger.valueOf(24));
        assertThat(perms.size()).isEqualTo(24);

        // Distinct tuples & no repeats inside a tuple
        var unique = perms.stream().map(Object::toString).collect(Collectors.toSet());
        assertThat(unique.size()).isEqualTo(perms.size());
        perms.forEach(tuple -> {
            assertThat(tuple.size()).isEqualTo(3);
            assertThat(allDistinct(tuple)).isTrue();
        });

        // Check that reverse is considered distinct (1,2,3) != (3,2,1)
        assertThat(perms.contains(List.of(1, 2, 3))).isTrue();
        assertThat(perms.contains(List.of(3, 2, 1))).isTrue();
        assertThat(List.of(3, 2, 1)).isNotEqualTo(List.of(1, 2, 3));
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
        tuples.forEach(t -> assertThat(allDistinct(t)).isTrue());

        // Spot check a few valid/invalid
        assertThat(tuples.contains(List.of(1, 2, 3))).isTrue(); // 1 from P1, 2 from P2, 3 from P3
        assertThat(tuples.contains(List.of(1, 2, 4))).isTrue();
        assertThat(tuples.contains(List.of(2, 2, 3))).isFalse(); // repeat 2
        assertThat(tuples.contains(List.of(1, 3, 3))).isFalse(); // repeat 3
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
        assertThat(set.size()).isEqualTo(unordered.size());
        unordered.forEach(tuple -> assertThat(isSorted(tuple)).isTrue());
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
