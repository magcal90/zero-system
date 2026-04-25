package com.zero.wagering.domain.application.service;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class BetCombinationCalculatorTest {

    private final BetCombinationCalculator calculator = new BetCombinationCalculator();

    @Test
    void handlesHighBitMasks() {
        BetSelectionCommand selection = new BetSelectionCommand(
                BetPoolType.FORECAST,
                SelectionFormat.BOX,
                List.of(Long.MIN_VALUE),
                null,
                Map.of()
        );

        assertThat(calculator.calculate(selection)).isEqualTo(1);
    }

    @Test
    void ignoresSuppliedLineCountAndComputesFromSelectionMasks() {
        BetSelectionCommand selection = new BetSelectionCommand(
                BetPoolType.TRIO,
                SelectionFormat.BOX,
                List.of(maskOf(1, 2, 3, 4)),
                99,
                Map.of()
        );

        assertThat(calculator.calculate(selection)).isEqualTo(4);
    }

    @Test
    void countsMultipleWinSelectionsAsSeparateCombinations() {
        BetSelectionCommand selection = new BetSelectionCommand(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(maskOf(1, 2, 3)),
                null,
                Map.of()
        );

        assertThat(calculator.calculate(selection)).isEqualTo(3);
    }

    @Test
    void countsMultiplePlaceSelectionsAsSeparateCombinations() {
        BetSelectionCommand selection = new BetSelectionCommand(
                BetPoolType.PLACE,
                SelectionFormat.SIMPLE,
                List.of(maskOf(2), maskOf(4), maskOf(6)),
                null,
                Map.of()
        );

        assertThat(calculator.calculate(selection)).isEqualTo(3);
    }

    @Test
    void countsPositionalSelectionsWithoutExpandingTupleObjects() {
        BetSelectionCommand selection = new BetSelectionCommand(
                BetPoolType.TIERCE,
                SelectionFormat.BANKER,
                List.of(maskOf(1, 2), maskOf(2, 3), maskOf(3, 4)),
                null,
                Map.of()
        );

        assertThat(calculator.calculate(selection)).isEqualTo(4);
    }

    private long maskOf(int... horses) {
        long mask = 0L;
        for (int horse : horses) {
            mask |= 1L << (horse - 1);
        }
        return mask;
    }
}
