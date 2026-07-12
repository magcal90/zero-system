package com.zero.settlement.domain.core.fixture.local;

import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class LocalDividendFixtureLoader {

    private LocalDividendFixtureLoader() {
    }

    public static LocalDividendFixture load(String resource) {
        InputStream stream = LocalDividendFixtureLoader.class.getClassLoader().getResourceAsStream(resource);
        if (stream == null) {
            throw new IllegalStateException("Missing local dividend fixture: " + resource);
        }
        Object loaded = new Yaml().load(stream);
        if (!(loaded instanceof Map<?, ?> root)) {
            throw new IllegalStateException("Invalid local dividend fixture root: " + resource);
        }
        return fixture(root);
    }

    @SuppressWarnings("unchecked")
    private static LocalDividendFixture fixture(Map<?, ?> root) {
        Map<?, ?> expected = map(root.get("expected"));
        return new LocalDividendFixture(
                text(root.get("name")),
                text(root.get("raceId")),
                text(root.get("product")),
                text(root.get("poolId")),
                text(root.get("poolType")),
                integer(root.get("declaredStarterCount")),
                text(root.get("roundingPolicy")),
                decimal(root.get("takeoutRate")),
                decimalOrDefault(root.get("incomingCarryForwardAmount"), "0.00"),
                decimalOrDefault(root.get("declaredAddedMoney"), "0.00"),
                ((List<?>) root.get("bets")).stream()
                        .map(row -> bet(map(row)))
                        .toList(),
                ((List<?>) root.get("raceResult")).stream()
                        .map(row -> placing(map(row)))
                        .toList(),
                new LocalDividendFixture.Expected(
                        strings((List<?>) expected.get("winningSelections")),
                        decimal(expected.get("grossPool")),
                        decimal(expected.get("refundAmount")),
                        decimal(expected.get("netInvestment")),
                        decimal(expected.get("takeout")),
                        decimal(expected.get("netPool")),
                        ((List<?>) expected.get("theoreticalWinningSelections")).stream()
                                .map(row -> selectionExpected(map(row)))
                                .toList(),
                        decimal(expected.get("settlementTotal")),
                        textOrDefault(expected.get("poolOutcome"), "PAYABLE"),
                        decimalOrDefault(expected.get("carryForwardAmount"), "0.00"),
                        decimalOrDefault(expected.get("voidRefundAmount"), "0.00")
                )
        );
    }

    private static LocalDividendFixture.Bet bet(Map<?, ?> row) {
        return new LocalDividendFixture.Bet(
                text(row.get("betId")),
                text(row.get("selectionKey")),
                decimal(row.get("units")),
                Boolean.TRUE.equals(row.get("refunded"))
        );
    }

    private static LocalDividendFixture.Placing placing(Map<?, ?> row) {
        return new LocalDividendFixture.Placing(
                integer(row.get("position")),
                text(row.get("runnerNumber"))
        );
    }

    private static LocalDividendFixture.SelectionExpected selectionExpected(Map<?, ?> row) {
        return new LocalDividendFixture.SelectionExpected(
                text(row.get("selectionKey")),
                text(row.get("backedStatus")),
                decimal(row.get("winningUnits")),
                decimal(row.get("theoreticalAllocationWeight")),
                decimal(row.get("finalPayoutAllocationWeight")),
                decimal(row.get("allocatedNetPool")),
                decimal(row.get("rawDividend")),
                decimal(row.get("declaredDividend")),
                decimal(row.get("dividendPayable")),
                decimal(row.get("fraction")),
                decimal(row.get("subsidyTopUp")),
                text(row.get("resultStatus"))
        );
    }

    private static List<String> strings(List<?> values) {
        return values.stream().map(LocalDividendFixtureLoader::text).toList();
    }

    private static Map<?, ?> map(Object value) {
        if (!(value instanceof Map<?, ?> map)) {
            throw new IllegalStateException("Expected object but got: " + value);
        }
        return map;
    }

    private static String text(Object value) {
        return Objects.toString(value, "");
    }

    private static String textOrDefault(Object value, String defaultValue) {
        String text = text(value);
        return text.isBlank() ? defaultValue : text;
    }

    private static int integer(Object value) {
        return Integer.parseInt(text(value));
    }

    private static BigDecimal decimal(Object value) {
        return new BigDecimal(text(value));
    }

    private static BigDecimal decimalOrDefault(Object value, String defaultValue) {
        String text = text(value);
        return new BigDecimal(text.isBlank() ? defaultValue : text);
    }
}
