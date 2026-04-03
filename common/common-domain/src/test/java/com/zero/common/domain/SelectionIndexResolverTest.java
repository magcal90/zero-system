package com.zero.common.domain;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SelectionIndexResolverTest {

    @Test
    void resolvesSimpleSingleRunnerToRunnerNumber() {
        BetSelection selection = new BetSelection(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(1L << 4),
                null,
                Map.of()
        );

        assertThat(SelectionIndexResolver.resolve(selection).orElse(-1)).isEqualTo(5);
    }

    @Test
    void resolvesRunner64Mask() {
        BetSelection selection = new BetSelection(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(Long.MIN_VALUE),
                null,
                Map.of()
        );

        assertThat(SelectionIndexResolver.resolve(selection).orElse(-1)).isEqualTo(64);
    }

    @Test
    void derivesDeterministicKeyForNonSimpleFormats() {
        BetSelection first = new BetSelection(
                BetPoolType.TIERCE,
                SelectionFormat.BOX,
                List.of(0b111L),
                null,
                Map.of()
        );
        BetSelection second = new BetSelection(
                BetPoolType.TIERCE,
                SelectionFormat.BOX,
                List.of(0b1110L),
                null,
                Map.of()
        );

        int firstKey = SelectionIndexResolver.resolve(first).orElse(-1);
        int secondKey = SelectionIndexResolver.resolve(second).orElse(-1);

        assertThat(firstKey > 0).isTrue();
        assertThat(secondKey > 0).isTrue();
        assertThat(secondKey).isNotEqualTo(firstKey);
    }
}
