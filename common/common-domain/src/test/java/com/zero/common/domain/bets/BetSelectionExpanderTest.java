package com.zero.common.domain.bets;

import com.zero.common.domain.BetSelection;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BetSelectionExpanderTest {

    @Test
    void expandsMultiRunnerWinIntoSimpleRunnerSelections() {
        BetSelection selection = new BetSelection(BetPoolType.WIN, SelectionFormat.SIMPLE, List.of(0b111L));

        assertThat(selectionKeys(selection))
                .containsExactly("WIN:1", "WIN:2", "WIN:3");
    }

    @Test
    void expandsForecastAsUnorderedPairs() {
        BetSelection selection = new BetSelection(BetPoolType.FORECAST, SelectionFormat.BOX, List.of(0b111L, 0b111L));

        assertThat(selectionKeys(selection))
                .containsExactly("FORECAST:1,2", "FORECAST:1,3", "FORECAST:2,3");
    }

    @Test
    void expandsTierceBoxAsOrderedExactFinishingOrders() {
        BetSelection selection = new BetSelection(BetPoolType.TIERCE, SelectionFormat.BOX, List.of(0b111L, 0b111L, 0b111L));

        assertThat(selectionKeys(selection))
                .containsExactly(
                        "TIERCE:1-2-3",
                        "TIERCE:1-3-2",
                        "TIERCE:2-1-3",
                        "TIERCE:2-3-1",
                        "TIERCE:3-1-2",
                        "TIERCE:3-2-1"
                );
    }

    @Test
    void keepsQuartetSimpleAsOrderedExactOrder() {
        BetSelection selection = new BetSelection(BetPoolType.QUARTET, SelectionFormat.SIMPLE, List.of(1L, 2L, 4L, 8L));

        assertThat(selectionKeys(selection))
                .containsExactly("QUARTET:1-2-3-4");
    }

    @Test
    void expandsTrioAsUnorderedThreeRunnerSelections() {
        BetSelection selection = new BetSelection(BetPoolType.TRIO, SelectionFormat.BOX, List.of(0b1111L));

        assertThat(selectionKeys(selection))
                .containsExactly("TRIO:1,2,3", "TRIO:1,2,4", "TRIO:1,3,4", "TRIO:2,3,4");
    }

    @Test
    void allowsSameRunnerNumberAcrossRollWinLegs() {
        BetSelection selection = new BetSelection(BetPoolType.ROLL_WIN, SelectionFormat.SIMPLE, List.of(1L, 1L));

        assertThat(selectionKeys(selection))
                .containsExactly("ROLL_WIN:L1:1/L2:1");
    }

    private List<String> selectionKeys(BetSelection selection) {
        return BetSelectionExpander.expand(selection).stream()
                .map(ExpandedSelection::selectionKey)
                .toList();
    }
}
