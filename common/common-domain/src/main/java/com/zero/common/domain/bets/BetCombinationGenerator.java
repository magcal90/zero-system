package com.zero.common.domain.bets;

import java.util.*;
import java.util.stream.Collectors;

/**
 * BetCombinationGenerator
 *
 * - Provides expansion for order-insensitive (COMBINATION) and order-sensitive (PERMUTATION) pools.
 * - Supports:
 *      (1) Single candidate set  → typical TRO/TCE UX
 *      (2) Per-position sets     → positional UX while still enforcing "no repeated horse"
 *
 * Implementation notes:
 * - Uses a 64-bit bitmask (horse number -> bit) for duplicate checks; assumes horse numbers are positive and <= 62..63 range.
 * - For canonical COMBINATION outputs, tuples are sorted ascending.
 * - Deterministic iteration order for reproducible results.
 */
public final class

BetCombinationGenerator {

    private BetCombinationGenerator() {}

    /**
     * Expand from a single pool of candidate horse numbers.
     * Example: numbers=[1,2,3,4], k=3
     *  - COMBINATION → [[1,2,3],[1,2,4],[1,3,4],[2,3,4]]
     *  - PERMUTATION → 24 ordered triples (4P3)
     */
    public static List<List<Integer>> expandFromSingleSet(List<Integer> numbers, int k, ExpansionMode mode) {
        Objects.requireNonNull(numbers, "numbers");
        Objects.requireNonNull(mode, "mode");
        if (k < 0 || k > numbers.size()) return List.of();

        // normalize & dedup input
        List<Integer> sorted = numbers.stream().distinct().sorted().collect(Collectors.toList());

        return switch (mode) {
            case COMBINATION -> combinations(sorted, k);
            case PERMUTATION -> permutations(sorted, k);
        };
    }

    /**
     * Expand from per-position candidate sets (1..m positions).
     * Enforces "no repeated horse" across positions.
     *
     * If orderMatters=true  → keep positional order (Tierce/Quartet-like).
     * If orderMatters=false → canonicalize tuples by sorting and deduplicate globally (Trio/Quadro-like).
     */
    public static List<List<Integer>> expandFromPositions(List<List<Integer>> positions, boolean orderMatters) {
        Objects.requireNonNull(positions, "positions");
        if (positions.isEmpty()) return List.of();

        // Normalize each position set
        List<List<Integer>> normalized = positions.stream()
                .map(pos -> pos == null ? List.<Integer>of() : pos.stream().distinct().sorted().collect(Collectors.toList()))
                .collect(Collectors.toList());

        // DFS with mask to prevent repeats
        List<List<Integer>> out = new ArrayList<>();
        dfsPositions(normalized, 0, 0L, new ArrayList<>(), out);

        if (orderMatters) {
            return out;
        } else {
            // Canonicalize by sorting each tuple, then dedupe
            LinkedHashSet<List<Integer>> set = new LinkedHashSet<>();
            for (List<Integer> tuple : out) {
                List<Integer> canon = new ArrayList<>(tuple);
                Collections.sort(canon);
                set.add(canon);
            }
            return new ArrayList<>(set);
        }
    }

    // ---------- Internal: single-set COMBINATION ----------
    private static List<List<Integer>> combinations(List<Integer> numbers, int k) {
        List<List<Integer>> result = new ArrayList<>();
        combDfs(numbers, 0, k, new ArrayList<>(), result);
        return result;
    }

    private static void combDfs(List<Integer> numbers, int start, int k,
                                List<Integer> cur, List<List<Integer>> out) {
        if (cur.size() == k) {
            // Already canonical because input is sorted and we advance start
            out.add(new ArrayList<>(cur));
            return;
        }
        for (int i = start; i < numbers.size(); i++) {
            cur.add(numbers.get(i));
            combDfs(numbers, i + 1, k, cur, out);
            cur.remove(cur.size() - 1);
        }
    }

    // ---------- Internal: single-set PERMUTATION ----------
    private static List<List<Integer>> permutations(List<Integer> numbers, int k) {
        List<List<Integer>> out = new ArrayList<>();
        permDfs(numbers, k, 0L, new ArrayList<>(), out);
        return out;
    }

    private static void permDfs(List<Integer> numbers, int k, long usedMask,
                                List<Integer> cur, List<List<Integer>> out) {
        if (cur.size() == k) {
            out.add(new ArrayList<>(cur));
            return;
        }
        for (int num : numbers) {
            long bit = bitOf(num);
            if ((usedMask & bit) != 0L) continue;
            cur.add(num);
            permDfs(numbers, k, usedMask | bit, cur, out);
            cur.remove(cur.size() - 1);
        }
    }

    // ---------- Internal: per-position DFS ----------
    private static void dfsPositions(List<List<Integer>> positions, int depth, long usedMask,
                                     List<Integer> cur, List<List<Integer>> out) {
        if (depth == positions.size()) {
            out.add(new ArrayList<>(cur));
            return;
        }
        for (int num : positions.get(depth)) {
            long bit = bitOf(num);
            if ((usedMask & bit) != 0L) continue;
            cur.add(num);
            dfsPositions(positions, depth + 1, usedMask | bit, cur, out);
            cur.remove(cur.size() - 1);
        }
    }

    // ---------- Helpers ----------
    private static long bitOf(int horse) {
        if (horse < 0 || horse > 62) {
            // NOTE: Adjustable guard. Typical race <= 20 runners; 62 leaves headroom.
            // If you truly need >62, switch to a BigInteger bitset strategy.
            throw new IllegalArgumentException("Horse number out of supported range for 64-bit mask: " + horse);
        }
        return 1L << horse;
    }
}
