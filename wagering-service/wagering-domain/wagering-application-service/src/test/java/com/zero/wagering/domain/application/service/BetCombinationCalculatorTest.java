package com.zero.wagering.domain.application.service;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BetCombinationCalculatorTest {

    @Test
    void handlesHighBitMasks() {
        BetCombinationCalculator calculator = new BetCombinationCalculator();
        BetSelectionCommand selection = new BetSelectionCommand(
                BetPoolType.FORECAST,
                SelectionFormat.BOX,
                List.of(Long.MIN_VALUE),
                null,
                Map.of()
        );

        assertEquals(1, calculator.calculate(selection));
    }
}
