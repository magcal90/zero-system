package com.zero.common.domain;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple in-memory registry that loads bet type definitions from YAML resources.
 * Supports both list- and map-based layouts to stay aligned with the evolving bet type schemas.
 */
public class YamlBetTypeRegistry implements BetTypeRegistry {

    private static final String DEFAULT_STRATEGY = "UNSPECIFIED";
    private final Map<String, BetTypeSpec> cache = new ConcurrentHashMap<>();

    public YamlBetTypeRegistry() {
    }

    public void register(BetTypeSpec spec) {
        Objects.requireNonNull(spec, "spec");
        cache.put(spec.code(), spec);
    }

    public void load(String resourcePath) throws IOException {
        if (resourcePath == null || resourcePath.isBlank()) {
            throw new IllegalArgumentException("resourcePath must not be blank");
        }

        LoaderOptions options = new LoaderOptions();
        options.setAllowDuplicateKeys(false);
        Yaml yaml = new Yaml(new SafeConstructor(options));

        Map<String, ?> root = parseYaml(resourcePath, yaml);
        List<Map<String, ?>> betTypeNodes = extractBetTypeNodes(root, resourcePath);

        Map<String, BetTypeSpec> loaded = new LinkedHashMap<>();
        for (Map<String, ?> node : betTypeNodes) {
            BetTypeSpec spec = toBetTypeSpec(node, resourcePath);
            BetTypeSpec previous = loaded.putIfAbsent(spec.code(), spec);
            if (previous != null) {
                throw new IOException("Duplicate bet type code '" + spec.code() + "' defined in " + resourcePath);
            }
        }

        cache.putAll(loaded);
    }

    @Override
    public Optional<BetTypeSpec> findByCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(cache.get(code));
    }

    @SuppressWarnings("unchecked")
    private Map<String, ?> parseYaml(String resourcePath, Yaml yaml) throws IOException {
        try (InputStream input = getClass().getResourceAsStream(resourcePath)) {
            if (input == null) {
                throw new IOException("Resource not found: " + resourcePath);
            }
            Object raw;
            try {
                raw = yaml.load(input);
            } catch (YAMLException e) {
                throw new IOException("Failed to parse YAML resource " + resourcePath, e);
            }
            if (!(raw instanceof Map<?, ?> rawMap)) {
                throw new IOException("Expected top-level mapping in " + resourcePath + " but got " + typeName(raw));
            }
            return (Map<String, ?>) rawMap;
        }
    }

    private List<Map<String, ?>> extractBetTypeNodes(Map<String, ?> root, String resourcePath) throws IOException {
        Object raw = firstNonNull(root.get("bet_types"), root.get("betTypes"), root.get("bet-types"));
        if (raw == null) {
            throw new IOException("No 'bet_types' or 'betTypes' section found in " + resourcePath);
        }
        List<Map<String, ?>> nodes = new ArrayList<>();
        if (raw instanceof Collection<?> collection) {
            int index = 0;
            for (Object element : collection) {
                index++;
                nodes.add(requireMap(element, "bet_types[" + index + "]", resourcePath));
            }
        } else if (raw instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!(entry.getKey() instanceof String code)) {
                    throw new IOException("betTypes keys must be strings in " + resourcePath);
                }
                Map<String, Object> node = new LinkedHashMap<>();
                node.putAll(requireMap(entry.getValue(), "betTypes[" + code + "]", resourcePath));
                node.putIfAbsent("code", code);
                nodes.add(node);
            }
        } else {
            throw new IOException("Expected betTypes collection/map in " + resourcePath + " but got " + typeName(raw));
        }
        return nodes;
    }

    private BetTypeSpec toBetTypeSpec(Map<String, ?> node, String resourcePath) throws IOException {
        String code = requireString(node, "code", resourcePath);
        String displayName = optionalString(node, "displayName");
        if (displayName == null) {
            displayName = optionalString(node, "name");
        }
        if (displayName == null || displayName.isBlank()) {
            displayName = code;
        }

        List<String> selectionFormats = listOfStrings(firstNonNull(node.get("formats"), node.get("selectionMethods")));
        List<LegSpec> legs = parseLegs(node.get("legs"), selectionFormats, code, resourcePath);
        SettlementSpec settlement = parseSettlement(node, code, resourcePath);
        Map<String, Object> attributes = extractAttributes(node, selectionFormats);

        return new BetTypeSpec(code, displayName, legs, settlement, attributes);
    }

    private List<LegSpec> parseLegs(Object rawLegs,
                                    List<String> defaultSelectionMethods,
                                    String code,
                                    String resourcePath) throws IOException {
        if (rawLegs == null) {
            return List.of(createDefaultLeg(defaultSelectionMethods));
        }
        if (!(rawLegs instanceof Collection<?> collection)) {
            throw new IOException("bet type " + code + " has non-collection legs in " + resourcePath);
        }
        List<LegSpec> legs = new ArrayList<>();
        int index = 0;
        for (Object element : collection) {
            index++;
            Map<String, ?> legNode = requireMap(element, "legs[" + index + "]", resourcePath);
            String legName = optionalString(legNode, "name");
            if (legName == null || legName.isBlank()) {
                legName = "leg-" + index;
            }
            boolean ordered = determineOrdered(legNode);
            int selectionsRequired = determineSelectionsRequired(legNode, ordered);
            List<String> allowed = listOfStrings(
                    firstNonNull(legNode.get("allowedSelectionMethods"), legNode.get("selectionMethods")));
            if (allowed.isEmpty()) {
                allowed = defaultSelectionMethods.isEmpty()
                        ? List.of()
                        : List.copyOf(defaultSelectionMethods);
            }
            legs.add(new LegSpec(legName, selectionsRequired, ordered, allowed));
        }
        return List.copyOf(legs);
    }

    private LegSpec createDefaultLeg(List<String> selectionMethods) {
        List<String> allowed = selectionMethods.isEmpty() ? List.of() : List.copyOf(selectionMethods);
        return new LegSpec("leg-1", 1, false, allowed);
    }

    private boolean determineOrdered(Map<String, ?> legNode) {
        Object ordered = legNode.get("ordered");
        if (ordered instanceof Boolean bool) {
            return bool;
        }
        String shape = optionalString(legNode, "shape");
        if (shape != null) {
            return "ORDERED_POSITIONS".equalsIgnoreCase(shape)
                    || "ORDERED".equalsIgnoreCase(shape);
        }
        return false;
    }

    private int determineSelectionsRequired(Map<String, ?> legNode, boolean ordered) {
        Integer explicit = toInteger(legNode.get("selectionsRequired"));
        if (explicit != null) {
            return explicit;
        }
        Integer selectionCount = toInteger(legNode.get(ordered ? "n" : "k"));
        if (selectionCount != null) {
            return selectionCount;
        }
        selectionCount = toInteger(legNode.get("size"));
        if (selectionCount != null) {
            return selectionCount;
        }
        return 1;
    }

    private SettlementSpec parseSettlement(Map<String, ?> node, String code, String resourcePath) throws IOException {
        Map<String, ?> settlementNode = optionalMap(node.get("settlement"), "settlement", resourcePath);
        String strategy = null;
        BigDecimal commissionRate = null;
        List<String> winningConditions = List.of();

        if (settlementNode != null) {
            strategy = firstNonBlank(optionalString(settlementNode, "strategy"),
                    optionalString(settlementNode, "matcher"),
                    optionalString(settlementNode, "type"));
            commissionRate = toBigDecimal(firstNonNull(settlementNode.get("commissionRate"),
                    settlementNode.get("commission_rate")));
            winningConditions = List.copyOf(listOfStrings(settlementNode.get("winningConditions")));
        }

        if (commissionRate == null) {
            commissionRate = toBigDecimal(firstNonNull(node.get("commissionRate"), node.get("commission_rate")));
        }
        if (commissionRate == null) {
            throw new IOException("Bet type " + code + " is missing commissionRate in " + resourcePath);
        }
        if (strategy == null || strategy.isBlank()) {
            strategy = DEFAULT_STRATEGY;
        }

        return new SettlementSpec(strategy, commissionRate, winningConditions);
    }

    private Map<String, Object> extractAttributes(Map<String, ?> node, List<String> selectionFormats) {
        Map<String, Object> attributes = new LinkedHashMap<>();
        if (!selectionFormats.isEmpty()) {
            attributes.put("selectionFormats", List.copyOf(selectionFormats));
        }
        for (Map.Entry<String, ?> entry : node.entrySet()) {
            String key = entry.getKey();
            if (Set.of("code", "name", "displayName", "legs", "formats", "selectionMethods", "settlement",
                    "commissionRate", "commission_rate").contains(key)) {
                continue;
            }
            Object value = entry.getValue();
            if (value != null) {
                attributes.put(key, value);
            }
        }
        return attributes.isEmpty() ? Map.of() : Map.copyOf(attributes);
    }

    private Map<String, ?> optionalMap(Object value, String path, String resourcePath) throws IOException {
        if (value == null) {
            return null;
        }
        return requireMap(value, path, resourcePath);
    }

    @SuppressWarnings("unchecked")
    private Map<String, ?> requireMap(Object value, String path, String resourcePath) throws IOException {
        if (!(value instanceof Map<?, ?> map)) {
            throw new IOException("Expected mapping for " + path + " in " + resourcePath + " but got " + typeName(value));
        }
        return (Map<String, ?>) map;
    }

    private String requireString(Map<String, ?> node, String key, String resourcePath) throws IOException {
        String value = optionalString(node, key);
        if (value == null || value.isBlank()) {
            throw new IOException("Missing '" + key + "' for bet type entry in " + resourcePath);
        }
        return value;
    }

    private String optionalString(Map<String, ?> node, String key) {
        Object raw = node.get(key);
        if (raw instanceof String str) {
            return str;
        }
        if (raw instanceof Enum<?> enumeration) {
            return enumeration.name();
        }
        return null;
    }

    private List<String> listOfStrings(Object value) {
        if (value == null) {
            return List.of();
        }
        if (value instanceof Collection<?> collection) {
            List<String> results = new ArrayList<>();
            for (Object element : collection) {
                String str = toStringValue(element);
                if (str != null && !str.isBlank()) {
                    results.add(str);
                }
            }
            return results.isEmpty() ? List.of() : List.copyOf(results);
        }
        String scalar = toStringValue(value);
        if (scalar == null || scalar.isBlank()) {
            return List.of();
        }
        return List.of(scalar);
    }

    private String toStringValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String str) {
            return str;
        }
        if (value instanceof Enum<?> enumeration) {
            return enumeration.name();
        }
        return String.valueOf(value);
    }

    private Integer toInteger(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String str) {
            try {
                return Integer.parseInt(str);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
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

    @SafeVarargs
    private Object firstNonNull(Object... values) {
        for (Object value : values) {
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private String typeName(Object value) {
        if (value == null) {
            return "null";
        }
        return value.getClass().getName();
    }
}
