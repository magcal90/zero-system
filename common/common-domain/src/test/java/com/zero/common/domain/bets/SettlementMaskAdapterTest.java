package com.zero.common.domain.bets;

import org.junit.jupiter.api.Test;
import java.util.List;

import static com.zero.common.domain.bets.ExpansionMode.*;
import static org.junit.jupiter.api.Assertions.*;

class SettlementMaskAdapterTest {

    @Test
    void unordered_masks_equal_regardless_of_order() {
        var bet1 = SettlementMaskAdapter.from(List.of(1,3,5), COMBINATION);
        var bet2 = SettlementMaskAdapter.from(List.of(5,1,3), COMBINATION);
        var result = SettlementMaskAdapter.from(List.of(1,3,5), COMBINATION);

        assertEquals(bet1.unordered(), bet2.unordered());
        assertTrue(SettlementMaskAdapter.matchesCombination(bet1, result));
        assertTrue(SettlementMaskAdapter.matchesCombination(bet2, result));
    }

    @Test
    void ordered_masks_differ_by_position() {
        var bet = SettlementMaskAdapter.from(List.of(1,3,5), PERMUTATION);
        var winSame = SettlementMaskAdapter.from(List.of(1,3,5), PERMUTATION);
        var winReversed = SettlementMaskAdapter.from(List.of(5,3,1), PERMUTATION);

        assertTrue(SettlementMaskAdapter.matchesPermutation(bet, winSame));
        assertFalse(SettlementMaskAdapter.matchesPermutation(bet, winReversed));
    }

    @Test
    void containsAll_for_partial_win() {
        var bet = SettlementMaskAdapter.from(List.of(1,2,3,4), COMBINATION);
        var win = SettlementMaskAdapter.from(List.of(2,3), COMBINATION);

        assertTrue(SettlementMaskAdapter.containsAll(bet, win));
        assertFalse(SettlementMaskAdapter.matchesCombination(bet, win));
    }

    @Test
    void bit_bounds_enforced() {
        assertThrows(IllegalArgumentException.class, () ->
                SettlementMaskAdapter.from(List.of(0,2,3), COMBINATION));
        assertThrows(IllegalArgumentException.class, () ->
                SettlementMaskAdapter.from(List.of(64), COMBINATION));
    }
}
