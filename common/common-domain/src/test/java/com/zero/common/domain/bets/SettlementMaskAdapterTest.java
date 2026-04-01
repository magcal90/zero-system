package com.zero.common.domain.bets;

import org.junit.jupiter.api.Test;
import java.util.List;

import static com.zero.common.domain.bets.ExpansionMode.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class SettlementMaskAdapterTest {

    @Test
    void unordered_masks_equal_regardless_of_order() {
        var bet1 = SettlementMaskAdapter.from(List.of(1,3,5), COMBINATION);
        var bet2 = SettlementMaskAdapter.from(List.of(5,1,3), COMBINATION);
        var result = SettlementMaskAdapter.from(List.of(1,3,5), COMBINATION);

        assertThat(bet2.unordered()).isEqualTo(bet1.unordered());
        assertThat(SettlementMaskAdapter.matchesCombination(bet1, result)).isTrue();
        assertThat(SettlementMaskAdapter.matchesCombination(bet2, result)).isTrue();
    }

    @Test
    void ordered_masks_differ_by_position() {
        var bet = SettlementMaskAdapter.from(List.of(1,3,5), PERMUTATION);
        var winSame = SettlementMaskAdapter.from(List.of(1,3,5), PERMUTATION);
        var winReversed = SettlementMaskAdapter.from(List.of(5,3,1), PERMUTATION);

        assertThat(SettlementMaskAdapter.matchesPermutation(bet, winSame)).isTrue();
        assertThat(SettlementMaskAdapter.matchesPermutation(bet, winReversed)).isFalse();
    }

    @Test
    void containsAll_for_partial_win() {
        var bet = SettlementMaskAdapter.from(List.of(1,2,3,4), COMBINATION);
        var win = SettlementMaskAdapter.from(List.of(2,3), COMBINATION);

        assertThat(SettlementMaskAdapter.containsAll(bet, win)).isTrue();
        assertThat(SettlementMaskAdapter.matchesCombination(bet, win)).isFalse();
    }

    @Test
    void bit_bounds_enforced() {
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() ->
                SettlementMaskAdapter.from(List.of(0, 2, 3), COMBINATION));
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() ->
                SettlementMaskAdapter.from(List.of(64), COMBINATION));
    }
}
