package com.zero.dividend.domain.core;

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
        DividendDeclaration declaration = calculator.declare(
                "pool-1",
                "race-1",
                new BigDecimal("9200.00"),
                Map.of(
                        1, new BigDecimal("3000"),
                        2, new BigDecimal("4000"),
                        5, new BigDecimal("2200")
                ),
                List.of(2, 5),
                Instant.parse("2025-01-01T00:00:00Z"),
                "v1",
                "HKD"
        );

        assertThat(declaration.dividends()).containsOnlyKeys(2, 5);
        assertThat(declaration.dividends().get(2)).isEqualByComparingTo("1.50");
        assertThat(declaration.dividends().get(5)).isEqualByComparingTo("1.50");
        assertThat(declaration.roundingMode()).isEqualTo("NEAREST_TENTH");
    }

    @Test
    void returnsEmptyDividendWhenNoWinningStake() {
        DividendDeclaration declaration = calculator.declare(
                "pool-1",
                "race-1",
                new BigDecimal("1000"),
                Map.of(
                        1, new BigDecimal("500")
                ),
                List.of(2),
                Instant.parse("2025-01-01T00:00:00Z"),
                "v1",
                "HKD"
        );

        assertThat(declaration.dividends()).isEmpty();
    }
}
