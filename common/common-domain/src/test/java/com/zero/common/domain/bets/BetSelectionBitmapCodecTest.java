package com.zero.common.domain.bets;

import com.zero.common.domain.BetSelection;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class BetSelectionBitmapCodecTest {

    @Test
    void roundTripRepresentativeSelections() {
        List<SelectionScenario> scenarios = List.of(
                scenario(BetTypeDefinition.WIN, BetPoolType.WIN, SelectionFormat.SIMPLE, "5", List.of(mask(5))),
                scenario(BetTypeDefinition.PLA, BetPoolType.PLACE, SelectionFormat.SIMPLE, "2-4-6", List.of(mask(2, 4, 6))),
                scenario(BetTypeDefinition.FCT, BetPoolType.FORECAST, SelectionFormat.BANKER, "1#2-3", List.of(mask(1), mask(2, 3))),
                scenario(BetTypeDefinition.TTT, BetPoolType.TRIPLE_TRIO, SelectionFormat.SIMPLE, "1-2-3/4-5-6/7-8-9", List.of(mask(1, 2, 3), mask(4, 5, 6), mask(7, 8, 9)))
        );

        for (SelectionScenario scenario : scenarios) {
            assertScenario(scenario);
        }
    }

    private void assertScenario(SelectionScenario scenario) {
        List<Long> encoded = BetSelectionBitmapCodec.encode(scenario.type(), scenario.format(), scenario.display());
        assertThat(encoded).as(scenario.label()).isEqualTo(scenario.expectedMasks());

        BetSelectionBitmapCodec.verify(scenario.type(), scenario.format(), encoded);

        String decoded = BetSelectionBitmapCodec.decode(scenario.type(), scenario.format(), encoded);
        assertThat(decoded).as(scenario.label()).isEqualTo(scenario.display());

        long expectedAggregate = aggregate(scenario.expectedMasks());
        assertThat(BetSelectionBitmapCodec.approximatedDividendBitmap(encoded)).as(scenario.label()).isEqualTo(expectedAggregate);
        assertThat(BetSelectionBitmapCodec.approximatedInvestmentBitmap(encoded)).as(scenario.label()).isEqualTo(expectedAggregate);

        BetSelection selection = new BetSelection(scenario.poolType(), scenario.format(), encoded);
        Bet bet = new Bet("bet-" + scenario.type().code() + '-' + scenario.format(),
                UUID.randomUUID().toString(),
                "pool-" + scenario.type().code(),
                List.of(selection),
                BigDecimal.ONE,
                BigDecimal.valueOf(2),
                1,
                BigDecimal.valueOf(2),
                BetStatus.ACCEPTED,
                Instant.parse("2024-01-01T00:00:00Z"));

        assertThat(bet.selections().size()).as(scenario.label()).isEqualTo(1);
        assertThat(bet.selections().get(0).placeMasks()).as(scenario.label()).isEqualTo(encoded);
    }

    private static long aggregate(List<Long> masks) {
        long value = 0L;
        for (long mask : masks) {
            value |= mask;
        }
        return value;
    }

    private static SelectionScenario scenario(BetTypeDefinition type,
                                              BetPoolType poolType,
                                              SelectionFormat format,
                                              String display,
                                              List<Long> expected) {
        return new SelectionScenario(type, poolType, format, display, expected);
    }

    private static long mask(int... runners) {
        long mask = 0L;
        for (int runner : runners) {
            mask |= 1L << (runner - 1);
        }
        return mask;
    }

    private record SelectionScenario(BetTypeDefinition type,
                                     BetPoolType poolType,
                                     SelectionFormat format,
                                     String display,
                                     List<Long> expectedMasks) {
        String label() {
            return type.code() + "-" + format + "-" + display;
        }
    }
}
