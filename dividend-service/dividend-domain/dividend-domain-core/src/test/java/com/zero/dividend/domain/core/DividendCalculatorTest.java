package com.zero.dividend.domain.core;

import com.zero.common.domain.SelectionIndexResolver;
import com.zero.common.domain.bets.BetSelectionBitmapCodec;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.BetTypeDefinition;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.race.RaceRunnerResult;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class DividendCalculatorTest {

    private final DividendCalculator calculator = new DividendCalculator();

    @Test
    void calculatesDividendWhenWinnersHaveStake() {
        DividendCalculator.DividendContext context = new DividendCalculator.DividendContext(
                "pool-1",
                "race-1",
                "WIN",
                new BigDecimal("9200.00"),
                new BigDecimal("9200.00"),
                Map.of(
                        2, new BigDecimal("4000"),
                        5, new BigDecimal("5200")
                ),
                List.of(new RaceRunnerResult(1, "2", false)),
                Instant.parse("2025-01-01T00:00:00Z"),
                "v1",
                "HKD"
        );

        DividendDeclaration declaration = calculator.declare(context);

        assertThat(declaration.dividends()).containsOnlyKeys(2);
        assertThat(declaration.dividends().get(2)).isEqualByComparingTo("2.00");
        assertThat(declaration.carryForward()).isFalse();
    }

    @Test
    void carriesForwardWhenNoWinningStake() {
        DividendCalculator.DividendContext context = new DividendCalculator.DividendContext(
                "pool-1",
                "race-1",
                "WIN",
                new BigDecimal("1000"),
                new BigDecimal("1000"),
                Map.of(1, new BigDecimal("500")),
                List.of(new RaceRunnerResult(1, "2", false)),
                Instant.parse("2025-01-01T00:00:00Z"),
                "v1",
                "HKD"
        );

        DividendDeclaration declaration = calculator.declare(context);

        assertThat(declaration.dividends()).isEmpty();
        assertThat(declaration.carryForward()).isTrue();
        assertThat(declaration.carryForwardAmount()).isEqualByComparingTo("1000");
    }

    @Test
    void roundsDividendDownToWholeDollar() {
        DividendCalculator.DividendContext context = new DividendCalculator.DividendContext(
                "pool-round",
                "race-round",
                "WIN",
                new BigDecimal("205.00"),
                new BigDecimal("205.00"),
                Map.of(1, new BigDecimal("100.00")),
                List.of(new RaceRunnerResult(1, "1", false)),
                Instant.parse("2025-01-01T00:00:00Z"),
                "v1",
                "HKD"
        );

        DividendDeclaration declaration = calculator.declare(context);

        assertThat(declaration.dividends().get(1)).isEqualByComparingTo("2.00");
    }

    @Test
    void appliesMinimumDividendAfterRoundingWhenConfiguredForPoolType() {
        DividendCalculator calculatorWithMinimum = new DividendCalculator(
                new DividendCalculator.MinimumDividendPolicy(new BigDecimal("1.00"), Set.of(BetPoolType.WIN))
        );
        DividendCalculator.DividendContext context = new DividendCalculator.DividendContext(
                "pool-min-win",
                "race-min-win",
                "WIN",
                new BigDecimal("83.00"),
                new BigDecimal("83.00"),
                Map.of(1, new BigDecimal("120.00")),
                List.of(new RaceRunnerResult(1, "1", false)),
                Instant.parse("2025-01-01T00:00:00Z"),
                "v1",
                "HKD"
        );

        DividendDeclaration declaration = calculatorWithMinimum.declare(context);

        // Raw dividend 83/120=0.6916..., rounded-down would be 0.00, minimum policy floors to 1.00.
        assertThat(declaration.dividends().get(1)).isEqualByComparingTo("1.00");
    }

    @Test
    void doesNotApplyMinimumDividendWhenPoolTypeNotConfigured() {
        DividendCalculator calculatorWithMinimum = new DividendCalculator(
                new DividendCalculator.MinimumDividendPolicy(new BigDecimal("1.00"), Set.of(BetPoolType.FORECAST))
        );
        DividendCalculator.DividendContext context = new DividendCalculator.DividendContext(
                "pool-min-disabled",
                "race-min-disabled",
                "WIN",
                new BigDecimal("83.00"),
                new BigDecimal("83.00"),
                Map.of(1, new BigDecimal("120.00")),
                List.of(new RaceRunnerResult(1, "1", false)),
                Instant.parse("2025-01-01T00:00:00Z"),
                "v1",
                "HKD"
        );

        DividendDeclaration declaration = calculatorWithMinimum.declare(context);

        assertThat(declaration.dividends().get(1)).isEqualByComparingTo("0.00");
    }

    @Test
    void calculatesForecastDividendForAnyOrderWinner() {
        int forecastMaskIndex = SelectionIndexResolver.resolveFromMasks(
                BetSelectionBitmapCodec.encode(BetTypeDefinition.FCT, SelectionFormat.SIMPLE, "4-7"),
                SelectionFormat.SIMPLE
        ).orElseThrow();
        int reverseForecastMaskIndex = SelectionIndexResolver.resolveFromMasks(
                BetSelectionBitmapCodec.encode(BetTypeDefinition.FCT, SelectionFormat.SIMPLE, "7-4"),
                SelectionFormat.SIMPLE
        ).orElseThrow();
        int forecastSelectionKeyIndex = SelectionIndexResolver.resolveSelectionKey("4-7").orElseThrow();

        DividendDeclaration declaration = calculator.declare(new DividendCalculator.DividendContext(
                "pool-fct",
                "race-fct",
                "FORECAST",
                new BigDecimal("1500.00"),
                new BigDecimal("1500.00"),
                Map.of(
                        forecastMaskIndex, new BigDecimal("20.00"),
                        reverseForecastMaskIndex, new BigDecimal("10.00"),
                        forecastSelectionKeyIndex, new BigDecimal("11.00")
                ),
                List.of(
                        new RaceRunnerResult(1, "4", false),
                        new RaceRunnerResult(2, "7", false),
                        new RaceRunnerResult(3, "2", false)
                ),
                Instant.parse("2025-01-01T00:00:00Z"),
                "v1",
                "HKD"
        ));

        assertThat(declaration.dividends())
                .containsEntry(forecastMaskIndex, new BigDecimal("36.00"))
                .containsEntry(reverseForecastMaskIndex, new BigDecimal("36.00"))
                .containsEntry(forecastSelectionKeyIndex, new BigDecimal("36.00"));
    }

    @Test
    void calculatesPlaceForecastDividendsAcrossTopThreePairs() {
        int pair47MaskIndex = SelectionIndexResolver.resolveFromMasks(
                BetSelectionBitmapCodec.encode(BetTypeDefinition.PFT, SelectionFormat.SIMPLE, "4-7"),
                SelectionFormat.SIMPLE
        ).orElseThrow();
        int pair42MaskIndex = SelectionIndexResolver.resolveFromMasks(
                BetSelectionBitmapCodec.encode(BetTypeDefinition.PFT, SelectionFormat.SIMPLE, "4-2"),
                SelectionFormat.SIMPLE
        ).orElseThrow();
        int pair72MaskIndex = SelectionIndexResolver.resolveFromMasks(
                BetSelectionBitmapCodec.encode(BetTypeDefinition.PFT, SelectionFormat.SIMPLE, "7-2"),
                SelectionFormat.SIMPLE
        ).orElseThrow();

        DividendDeclaration declaration = calculator.declare(new DividendCalculator.DividendContext(
                "pool-pft",
                "race-pft",
                "PLACE_FORECAST",
                new BigDecimal("2100.00"),
                new BigDecimal("2100.00"),
                Map.of(
                        pair47MaskIndex, new BigDecimal("25.00"),
                        pair42MaskIndex, new BigDecimal("44.00"),
                        pair72MaskIndex, new BigDecimal("62.00")
                ),
                List.of(
                        new RaceRunnerResult(1, "4", false),
                        new RaceRunnerResult(2, "7", false),
                        new RaceRunnerResult(3, "2", false),
                        new RaceRunnerResult(4, "9", false)
                ),
                Instant.parse("2025-01-01T00:00:00Z"),
                "v1",
                "HKD"
        ));

        assertThat(declaration.dividends())
                .containsEntry(pair47MaskIndex, new BigDecimal("28.00"))
                .containsEntry(pair42MaskIndex, new BigDecimal("15.00"))
                .containsEntry(pair72MaskIndex, new BigDecimal("11.00"));
    }

    @Test
    void calculatesTrioDividendForUnorderedTopThreeWinner() {
        int trioMaskIndex = SelectionIndexResolver.resolveFromMasks(
                BetSelectionBitmapCodec.encode(BetTypeDefinition.TRI, SelectionFormat.SIMPLE, "2-4-7"),
                SelectionFormat.SIMPLE
        ).orElseThrow();
        int trioSelectionKeyIndex = SelectionIndexResolver.resolveSelectionKey("2-4-7").orElseThrow();

        DividendDeclaration declaration = calculator.declare(new DividendCalculator.DividendContext(
                "pool-tri",
                "race-tri",
                "TRIO",
                new BigDecimal("1300.00"),
                new BigDecimal("1300.00"),
                Map.of(
                        trioMaskIndex, new BigDecimal("20.00"),
                        trioSelectionKeyIndex, new BigDecimal("9.00")
                ),
                List.of(
                        new RaceRunnerResult(1, "4", false),
                        new RaceRunnerResult(2, "7", false),
                        new RaceRunnerResult(3, "2", false)
                ),
                Instant.parse("2025-01-01T00:00:00Z"),
                "v1",
                "HKD"
        ));

        assertThat(declaration.dividends())
                .containsEntry(trioMaskIndex, new BigDecimal("44.00"))
                .containsEntry(trioSelectionKeyIndex, new BigDecimal("44.00"));
    }

    @Test
    void calculatesOrderedDividendsForTierceAndQuartet() {
        int tierceMaskIndex = SelectionIndexResolver.resolveFromMasks(
                BetSelectionBitmapCodec.encode(BetTypeDefinition.TCE, SelectionFormat.SIMPLE, "4-7-2"),
                SelectionFormat.SIMPLE
        ).orElseThrow();
        int quartetMaskIndex = SelectionIndexResolver.resolveFromMasks(
                BetSelectionBitmapCodec.encode(BetTypeDefinition.QTT, SelectionFormat.SIMPLE, "4-7-2-9"),
                SelectionFormat.SIMPLE
        ).orElseThrow();

        DividendDeclaration tierceDeclaration = calculator.declare(new DividendCalculator.DividendContext(
                "pool-tce",
                "race-tce",
                "TIERCE",
                new BigDecimal("900.00"),
                new BigDecimal("900.00"),
                Map.of(tierceMaskIndex, new BigDecimal("17.00")),
                List.of(
                        new RaceRunnerResult(1, "4", false),
                        new RaceRunnerResult(2, "7", false),
                        new RaceRunnerResult(3, "2", false)
                ),
                Instant.parse("2025-01-01T00:00:00Z"),
                "v1",
                "HKD"
        ));
        DividendDeclaration quartetDeclaration = calculator.declare(new DividendCalculator.DividendContext(
                "pool-qtt",
                "race-qtt",
                "QUARTET",
                new BigDecimal("1600.00"),
                new BigDecimal("1600.00"),
                Map.of(quartetMaskIndex, new BigDecimal("11.00")),
                List.of(
                        new RaceRunnerResult(1, "4", false),
                        new RaceRunnerResult(2, "7", false),
                        new RaceRunnerResult(3, "2", false),
                        new RaceRunnerResult(4, "9", false)
                ),
                Instant.parse("2025-01-01T00:00:00Z"),
                "v1",
                "HKD"
        ));

        assertThat(tierceDeclaration.dividends()).containsEntry(tierceMaskIndex, new BigDecimal("52.00"));
        assertThat(quartetDeclaration.dividends()).containsEntry(quartetMaskIndex, new BigDecimal("145.00"));
    }
}
