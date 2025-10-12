package com.zero.common.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Type-safe view over {@link BetTypeSpec#attributes()} exposing commonly used rule fields.
 * <p>
 * This adapter keeps validation and settlement components decoupled from the raw YAML payload
 * while ensuring the rule metadata captured in {@code bet-rules.yaml} remains authoritative.
 */
public final class BetTypeRules {

    private final BetTypeSpec spec;
    private final BigDecimal unitStake;
    private final Integer minStarters;
    private final Integer minStartersPerLeg;
    private final Integer legCount;
    private final String nonStarterHandling;
    private final String deadHeatHandling;
    private final boolean carryForwardOnNoWinners;
    private final List<String> fallbackOrder;
    private final String insufficientFinishersRule;
    private final Map<String, String> insufficientFinishersByLeg;
    private final Map<String, String> voidLegPolicy;
    private final RollRules rollRules;

    private BetTypeRules(BetTypeSpec spec,
                         BigDecimal unitStake,
                         Integer minStarters,
                         Integer minStartersPerLeg,
                         Integer legCount,
                         String nonStarterHandling,
                         String deadHeatHandling,
                         boolean carryForwardOnNoWinners,
                         List<String> fallbackOrder,
                         String insufficientFinishersRule,
                         Map<String, String> insufficientFinishersByLeg,
                         Map<String, String> voidLegPolicy,
                         RollRules rollRules) {
        this.spec = Objects.requireNonNull(spec, "spec");
        this.unitStake = unitStake;
        this.minStarters = minStarters;
        this.minStartersPerLeg = minStartersPerLeg;
        this.legCount = legCount;
        this.nonStarterHandling = nonStarterHandling;
        this.deadHeatHandling = deadHeatHandling;
        this.carryForwardOnNoWinners = carryForwardOnNoWinners;
        this.fallbackOrder = fallbackOrder.isEmpty() ? List.of() : List.copyOf(fallbackOrder);
        this.insufficientFinishersRule = insufficientFinishersRule;
        this.insufficientFinishersByLeg = insufficientFinishersByLeg.isEmpty()
                ? Map.of()
                : Map.copyOf(insufficientFinishersByLeg);
        this.voidLegPolicy = voidLegPolicy.isEmpty()
                ? Map.of()
                : Map.copyOf(voidLegPolicy);
        this.rollRules = rollRules;
    }

    public static BetTypeRules from(BetTypeSpec spec) {
        Map<String, Object> attributes = spec.attributes();

        BigDecimal unitStake = asBigDecimal(attributes.get("unitStake"));
        Integer overallMinStarters = null;
        Integer perLegMinStarters = null;
        Object minStartersRaw = attributes.get("minStarters");
        if (minStartersRaw instanceof Map<?, ?> map) {
            overallMinStarters = asInteger(map.get("overall"));
            perLegMinStarters = asInteger(map.get("perLeg"));
        } else {
            overallMinStarters = asInteger(minStartersRaw);
        }

        Integer legCount = asInteger(attributes.get("legCount"));
        String nonStarterHandling = asString(attributes.get("nonStarterHandling"));
        String deadHeatHandling = asString(attributes.get("deadHeatHandling"));
        boolean carryForward = asBoolean(attributes.get("carryForwardOnNoWinners"), false);
        List<String> fallbackOrder = asStringList(attributes.get("fallbackOrder"));

        String insufficientRule = null;
        Map<String, String> insufficientByLeg = Collections.emptyMap();
        Object insufficientRaw = attributes.get("insufficientFinishers");
        if (insufficientRaw instanceof Map<?, ?> map) {
            insufficientByLeg = toStringMap(map);
        } else {
            insufficientRule = asString(insufficientRaw);
        }

        Map<String, String> voidLegPolicy = Collections.emptyMap();
        Object voidLegRaw = attributes.get("voidLegPolicy");
        if (voidLegRaw instanceof Map<?, ?> map) {
            voidLegPolicy = toStringMap(map);
        }

        RollRules rollRules = parseRollRules(attributes);

        return new BetTypeRules(
                spec,
                unitStake,
                overallMinStarters,
                perLegMinStarters,
                legCount,
                nonStarterHandling,
                deadHeatHandling,
                carryForward,
                fallbackOrder,
                insufficientRule,
                insufficientByLeg,
                voidLegPolicy,
                rollRules
        );
    }

    public BetTypeSpec spec() {
        return spec;
    }

    public Optional<BigDecimal> unitStake() {
        return Optional.ofNullable(unitStake);
    }

    public OptionalInt minStarters() {
        return optionalInt(minStarters);
    }

    public OptionalInt minStartersPerLeg() {
        return optionalInt(minStartersPerLeg);
    }

    public OptionalInt legCount() {
        return optionalInt(legCount);
    }

    public Optional<String> nonStarterHandling() {
        return Optional.ofNullable(nonStarterHandling);
    }

    public Optional<String> deadHeatHandling() {
        return Optional.ofNullable(deadHeatHandling);
    }

    public boolean carryForwardOnNoWinners() {
        return carryForwardOnNoWinners;
    }

    public Optional<List<String>> fallbackOrder() {
        return fallbackOrder.isEmpty() ? Optional.empty() : Optional.of(fallbackOrder);
    }

    public Optional<String> insufficientFinishersRule() {
        return Optional.ofNullable(insufficientFinishersRule);
    }

    public Map<String, String> insufficientFinishersByLeg() {
        return insufficientFinishersByLeg;
    }

    public Optional<Map<String, String>> voidLegPolicy() {
        return voidLegPolicy.isEmpty() ? Optional.empty() : Optional.of(voidLegPolicy);
    }

    public Optional<RollRules> rollRules() {
        return Optional.ofNullable(rollRules);
    }

    private static RollRules parseRollRules(Map<String, Object> attributes) {
        Object legLimitsRaw = attributes.get("legLimits");
        Integer minLegs = null;
        Integer maxLegs = null;
        if (legLimitsRaw instanceof Map<?, ?> map) {
            minLegs = asInteger(map.get("min"));
            maxLegs = asInteger(map.get("max"));
        }

        List<String> underlyingPools = asStringList(attributes.get("underlyingPools"));
        boolean winningsRollForward = asBoolean(attributes.get("winningsRollForward"), false);
        String settlementDependency = asString(attributes.get("settlementDependency"));

        if (minLegs == null && maxLegs == null && underlyingPools.isEmpty()
                && !winningsRollForward && settlementDependency == null) {
            return null;
        }
        return new RollRules(minLegs, maxLegs, underlyingPools, winningsRollForward, settlementDependency);
    }

    private static OptionalInt optionalInt(Integer value) {
        return value == null ? OptionalInt.empty() : OptionalInt.of(value);
    }

    private static BigDecimal asBigDecimal(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            if (number instanceof Byte || number instanceof Short || number instanceof Integer || number instanceof Long) {
                return BigDecimal.valueOf(number.longValue());
            }
            return BigDecimal.valueOf(number.doubleValue());
        }
        if (value instanceof String str) {
            String cleaned = str.trim();
            if (cleaned.isEmpty()) {
                return null;
            }
            return new BigDecimal(cleaned);
        }
        return null;
    }

    private static Integer asInteger(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String str) {
            String cleaned = str.trim();
            if (cleaned.isEmpty()) {
                return null;
            }
            try {
                return Integer.parseInt(cleaned);
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        return null;
    }

    private static boolean asBoolean(Object value, boolean defaultValue) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof String str) {
            String cleaned = str.trim().toLowerCase(Locale.ROOT);
            if ("true".equals(cleaned)) {
                return true;
            }
            if ("false".equals(cleaned)) {
                return false;
            }
        }
        return defaultValue;
    }

    private static String asString(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String str) {
            String cleaned = str.trim();
            return cleaned.isEmpty() ? null : cleaned;
        }
        return String.valueOf(value);
    }

    @SuppressWarnings("unchecked")
    private static List<String> asStringList(Object value) {
        if (value == null) {
            return List.of();
        }
        if (value instanceof List<?> list) {
            List<String> results = new ArrayList<>();
            for (Object element : list) {
                String str = asString(element);
                if (str != null && !str.isBlank()) {
                    results.add(str);
                }
            }
            return results.isEmpty() ? List.of() : List.copyOf(results);
        }
        String scalar = asString(value);
        if (scalar == null || scalar.isBlank()) {
            return List.of();
        }
        return List.of(scalar);
    }

    private static Map<String, String> toStringMap(Map<?, ?> map) {
        Map<String, String> result = new HashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            Object key = entry.getKey();
            if (key == null) {
                continue;
            }
            String value = asString(entry.getValue());
            if (value != null && !value.isBlank()) {
                result.put(key.toString(), value);
            }
        }
        return result;
    }

    /**
     * Aggregated Roll bet configuration parameters.
     */
    public static final class RollRules {
        private final Integer minLegs;
        private final Integer maxLegs;
        private final List<String> underlyingPools;
        private final boolean winningsRollForward;
        private final String settlementDependency;

        private RollRules(Integer minLegs,
                          Integer maxLegs,
                          List<String> underlyingPools,
                          boolean winningsRollForward,
                          String settlementDependency) {
            this.minLegs = minLegs;
            this.maxLegs = maxLegs;
            this.underlyingPools = underlyingPools.isEmpty() ? List.of() : List.copyOf(underlyingPools);
            this.winningsRollForward = winningsRollForward;
            this.settlementDependency = settlementDependency;
        }

        public OptionalInt minLegs() {
            return optionalInt(minLegs);
        }

        public OptionalInt maxLegs() {
            return optionalInt(maxLegs);
        }

        public Optional<List<String>> underlyingPools() {
            return underlyingPools.isEmpty() ? Optional.empty() : Optional.of(underlyingPools);
        }

        public boolean winningsRollForward() {
            return winningsRollForward;
        }

        public Optional<String> settlementDependency() {
            return Optional.ofNullable(settlementDependency);
        }
    }
}
