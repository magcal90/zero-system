package com.zero.settlement.domain.core;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Immutable lookup table describing how Place Forecast pools should apportion net pools during dead heats.
 * Values are sourced from {@code docs/design/domain/rules/place-forecast-dead-heat.yaml}.
 */
public final class PlaceForecastDeadHeatTable {

    public enum Stage {
        FIRST,
        SECOND,
        THIRD;

        private static Stage fromKey(String key) {
            return switch (key.toLowerCase(Locale.ROOT)) {
                case "firstplace" -> FIRST;
                case "secondplace" -> SECOND;
                case "thirdplace" -> THIRD;
                default -> throw new IllegalArgumentException("Unknown stage key: " + key);
            };
        }
    }

    public record FractionRule(List<String> positions, int combinations, BigDecimal fraction) {
        public FractionRule {
            positions = List.copyOf(Objects.requireNonNull(positions, "positions"));
            fraction = Objects.requireNonNull(fraction, "fraction");
        }
    }

    private final Map<Stage, Map<Integer, List<FractionRule>>> table;

    private PlaceForecastDeadHeatTable(Map<Stage, Map<Integer, List<FractionRule>>> table) {
        EnumMap<Stage, Map<Integer, List<FractionRule>>> copy = new EnumMap<>(Stage.class);
        table.forEach((stage, rulesByCount) -> {
            Map<Integer, List<FractionRule>> inner = new java.util.HashMap<>();
            rulesByCount.forEach((count, rules) -> inner.put(count, List.copyOf(rules)));
            copy.put(stage, Collections.unmodifiableMap(inner));
        });
        this.table = Collections.unmodifiableMap(copy);
    }

    public static PlaceForecastDeadHeatTable loadDefault() {
        return loadFromResource("/rules/place-forecast-dead-heat.yaml");
    }

    public static PlaceForecastDeadHeatTable loadFromResource(String resourcePath) {
        Objects.requireNonNull(resourcePath, "resourcePath");
        LoaderOptions options = new LoaderOptions();
        options.setAllowDuplicateKeys(false);
        Yaml yaml = new Yaml(new SafeConstructor(options));

        try (InputStream input = PlaceForecastDeadHeatTable.class.getResourceAsStream(resourcePath)) {
            if (input == null) {
                throw new IllegalStateException("Dead heat table resource not found: " + resourcePath);
            }
            Object rawData;
            try {
                rawData = yaml.load(input);
            } catch (YAMLException e) {
                throw new IllegalStateException("Failed to parse dead heat table " + resourcePath, e);
            }
            if (!(rawData instanceof Map<?, ?> rawMap)) {
                throw new IllegalStateException("Expected mapping at root of " + resourcePath);
            }
            return new PlaceForecastDeadHeatTable(parseTable(rawMap));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read dead heat table " + resourcePath, e);
        }
    }

    public List<FractionRule> rules(Stage stage, int runnersInDeadHeat) {
        Objects.requireNonNull(stage, "stage");
        if (runnersInDeadHeat < 2) {
            return List.of();
        }
        return Optional.ofNullable(table.get(stage))
                .map(map -> map.get(runnersInDeadHeat))
                .orElse(List.of());
    }

    private static Map<Stage, Map<Integer, List<FractionRule>>> parseTable(Map<?, ?> root) {
        Object section = root.get("placeForecastDeadHeat");
        if (!(section instanceof Map<?, ?> sectionMap)) {
            throw new IllegalStateException("Missing 'placeForecastDeadHeat' section in dead heat table");
        }
        EnumMap<Stage, Map<Integer, List<FractionRule>>> table = new EnumMap<>(Stage.class);
        for (Map.Entry<?, ?> entry : sectionMap.entrySet()) {
            if (!(entry.getKey() instanceof String stageKey) || !(entry.getValue() instanceof Map<?, ?> stageMap)) {
                continue;
            }
            Stage stage = Stage.fromKey(stageKey);
            Map<Integer, List<FractionRule>> rulesByCount = new java.util.HashMap<>();

            for (Map.Entry<?, ?> heatEntry : stageMap.entrySet()) {
                if (!(heatEntry.getKey() instanceof String heatKey) || !(heatEntry.getValue() instanceof List<?> rawRules)) {
                    continue;
                }
                int participants = parseParticipants(heatKey);
                List<FractionRule> rules = new ArrayList<>();
                for (Object item : rawRules) {
                    if (!(item instanceof Map<?, ?> ruleMap)) {
                        continue;
                    }
                    List<String> positions = asStringList(ruleMap.get("positions"));
                    int combinations = asInt(ruleMap.get("combinations"));
                    BigDecimal fraction = parseFraction(ruleMap.get("fractionPerCombination"));
                    rules.add(new FractionRule(positions, combinations, fraction));
                }
                if (!rules.isEmpty()) {
                    rulesByCount.put(participants, List.copyOf(rules));
                }
            }
            table.put(stage, Collections.unmodifiableMap(rulesByCount));
        }
        return table;
    }

    private static int parseParticipants(String key) {
        String normalized = key.toLowerCase(Locale.ROOT).replace("deadheat", "");
        try {
            return Integer.parseInt(normalized);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Unable to derive participant count from key: " + key, e);
        }
    }

    private static List<String> asStringList(Object value) {
        if (value instanceof List<?> list) {
            List<String> results = new ArrayList<>();
            for (Object element : list) {
                if (element != null) {
                    results.add(element.toString());
                }
            }
            return results;
        }
        if (value == null) {
            return List.of();
        }
        return List.of(value.toString());
    }

    private static int asInt(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String str) {
            return Integer.parseInt(str);
        }
        throw new IllegalStateException("Unable to coerce value to int: " + value);
    }

    private static BigDecimal parseFraction(Object value) {
        if (value == null) {
            throw new IllegalStateException("fractionPerCombination is required");
        }
        String str = value.toString().trim();
        if (str.contains("/")) {
            String[] parts = str.split("/", 2);
            BigDecimal numerator = new BigDecimal(parts[0].trim());
            BigDecimal denominator = new BigDecimal(parts[1].trim());
            if (denominator.compareTo(BigDecimal.ZERO) == 0) {
                throw new IllegalStateException("Denominator must not be zero: " + str);
            }
            return numerator.divide(denominator, 10, RoundingMode.HALF_UP);
        }
        return new BigDecimal(str);
    }
}
