package com.zero.common.domain.bets;

import java.util.*;

/**
 * SettlementMaskAdapter
 *
 * Encodes and compares bet selections as 64-bit masks for fast settlement.
 * Supports both COMBINATION (unordered) and PERMUTATION (ordered) pools.
 *
 * Constraints:
 *  - Horse numbers must be 1..63 (bit positions).
 *  - Uses long masks for compactness and O(1) comparisons.
 */
public final class SettlementMaskAdapter {

    private SettlementMaskAdapter() {}

    /** Represents either a single unordered mask or ordered array of positional masks. */
    public record BetMask(long[] masks) {

        public boolean isOrdered() {
            return masks.length > 1;
        }

        public long unordered() {
            return masks[0];
        }

        public long[] ordered() {
            return masks;
        }

        @Override
        @SuppressWarnings("NullableProblems")
        public String toString() {
            if (isOrdered()) {
                return Arrays.toString(masks);
            } else {
                return Long.toBinaryString(masks[0]);
            }
        }
    }

    /** Create mask for an unordered combination (e.g. TRIO, QUADRO). */
    public static BetMask fromUnordered(List<Integer> horses) {
        Objects.requireNonNull(horses);
        long mask = 0L;
        for (int h : horses) {
            mask |= bitOf(h);
        }
        return new BetMask(new long[]{mask});
    }

    /** Create masks for ordered permutation (e.g. TIERCE, QUARTET). */
    public static BetMask fromOrdered(List<Integer> horses) {
        Objects.requireNonNull(horses);
        long[] masks = new long[horses.size()];
        for (int i = 0; i < horses.size(); i++) {
            masks[i] = bitOf(horses.get(i));
        }
        return new BetMask(masks);
    }

    /** Generic factory selecting mode. */
    public static BetMask from(List<Integer> horses, ExpansionMode mode) {
        return switch (mode) {
            case COMBINATION -> fromUnordered(horses);
            case PERMUTATION -> fromOrdered(horses);
        };
    }

    /** True if unordered bet exactly matches winning result. */
    public static boolean matchesCombination(BetMask bet, BetMask result) {
        return !bet.isOrdered() && !result.isOrdered() &&
                bet.unordered() == result.unordered();
    }

    /** True if unordered bet contains all winning bits (partial wins). */
    public static boolean containsAll(BetMask bet, BetMask result) {
        return !bet.isOrdered() && !result.isOrdered() &&
                (bet.unordered() & result.unordered()) == result.unordered();
    }

    /** True if ordered bet matches all positions exactly. */
    public static boolean matchesPermutation(BetMask bet, BetMask result) {
        if (!bet.isOrdered() || !result.isOrdered()) return false;
        if (bet.masks.length != result.masks.length) return false;
        for (int i = 0; i < bet.masks.length; i++) {
            if (bet.masks[i] != result.masks[i]) return false;
        }
        return true;
    }

    // Helper
    private static long bitOf(int horse) {
        if (horse < 1 || horse > 63)
            throw new IllegalArgumentException("Horse number must be 1..63: " + horse);
        return 1L << horse;
    }
}
