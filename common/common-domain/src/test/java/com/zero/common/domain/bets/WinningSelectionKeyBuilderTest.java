package com.zero.common.domain.bets;

import com.zero.common.domain.events.race.RaceRunnerResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WinningSelectionKeyBuilderTest {

    @Test
    void buildsUnorderedForecastWinnerKey() {
        assertThat(WinningSelectionKeyBuilder.winningKeys(BetPoolType.FORECAST, placings()))
                .containsExactly("FORECAST:4,7");
    }

    @Test
    void buildsOrderedTierceAndQuartetWinnerKeys() {
        assertThat(WinningSelectionKeyBuilder.winningKeys(BetPoolType.TIERCE, placings()))
                .containsExactly("TIERCE:4-7-2");
        assertThat(WinningSelectionKeyBuilder.winningKeys(BetPoolType.QUARTET, placings()))
                .containsExactly("QUARTET:4-7-2-9");
    }

    @Test
    void buildsPlaceForecastTopThreePairKeys() {
        assertThat(WinningSelectionKeyBuilder.winningKeys(BetPoolType.PLACE_FORECAST, placings()))
                .containsExactly("PLACE_FORECAST:4,7", "PLACE_FORECAST:2,4", "PLACE_FORECAST:2,7");
    }

    private List<RaceRunnerResult> placings() {
        return List.of(
                new RaceRunnerResult(1, "4", false),
                new RaceRunnerResult(2, "7", false),
                new RaceRunnerResult(3, "2", false),
                new RaceRunnerResult(4, "9", false)
        );
    }
}
