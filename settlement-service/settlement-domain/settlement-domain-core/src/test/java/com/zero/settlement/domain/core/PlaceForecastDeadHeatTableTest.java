package com.zero.settlement.domain.core;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaceForecastDeadHeatTableTest {

    @Test
    void loadsDefaultTable() {
        PlaceForecastDeadHeatTable table = PlaceForecastDeadHeatTable.loadDefault();

        List<PlaceForecastDeadHeatTable.FractionRule> rules =
                table.rules(PlaceForecastDeadHeatTable.Stage.SECOND, 3);

        assertEquals(2, rules.size());
        PlaceForecastDeadHeatTable.FractionRule firstRule = rules.get(0);
        assertEquals(3, firstRule.combinations());
        assertEquals(0, firstRule.fraction().compareTo(new BigDecimal("0.1666666667")));
    }

    @Test
    void returnsEmptyForUnknownCombinationCount() {
        PlaceForecastDeadHeatTable table = PlaceForecastDeadHeatTable.loadDefault();

        assertTrue(table.rules(PlaceForecastDeadHeatTable.Stage.FIRST, 5).isEmpty());
    }
}
