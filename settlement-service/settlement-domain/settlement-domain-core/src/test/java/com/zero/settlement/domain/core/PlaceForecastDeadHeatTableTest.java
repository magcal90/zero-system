package com.zero.settlement.domain.core;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PlaceForecastDeadHeatTableTest {

    @Test
    void loadsDefaultTable() {
        PlaceForecastDeadHeatTable table = PlaceForecastDeadHeatTable.loadDefault();

        List<PlaceForecastDeadHeatTable.FractionRule> rules =
                table.rules(PlaceForecastDeadHeatTable.Stage.SECOND, 3);

        assertThat(rules.size()).isEqualTo(2);
        PlaceForecastDeadHeatTable.FractionRule firstRule = rules.get(0);
        assertThat(firstRule.combinations()).isEqualTo(3);
        assertThat(firstRule.fraction().compareTo(new BigDecimal("0.1666666667"))).isEqualTo(0);
    }

    @Test
    void returnsEmptyForUnknownCombinationCount() {
        PlaceForecastDeadHeatTable table = PlaceForecastDeadHeatTable.loadDefault();

        assertThat(table.rules(PlaceForecastDeadHeatTable.Stage.FIRST, 5).isEmpty()).isTrue();
    }
}
