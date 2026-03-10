package com.zero.dividend.domain.core;

import com.zero.common.domain.events.race.RaceRunnerResult;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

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
        assertThat(declaration.dividends().get(2)).isEqualByComparingTo("2.30");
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
    void roundsDividendToNearestTenthUsingHalfUp() {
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

        assertThat(declaration.dividends().get(1)).isEqualByComparingTo("2.10");
    }
}
