package com.zero.common.domain;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable configuration document for a bet type as captured in bet-types.schema.
 */
public final class BetTypeSpec {

    private final String code;
    private final String displayName;
    private final List<LegSpec> legs;
    private final SettlementSpec settlement;
    private final Map<String, Object> attributes;

    public BetTypeSpec(String code,
                       String displayName,
                       List<LegSpec> legs,
                       SettlementSpec settlement,
                       Map<String, Object> attributes) {
        this.code = Objects.requireNonNull(code, "code");
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.legs = List.copyOf(Objects.requireNonNull(legs, "legs"));
        this.settlement = Objects.requireNonNull(settlement, "settlement");
        this.attributes = Map.copyOf(Objects.requireNonNull(attributes, "attributes"));
    }

    public String code() {
        return code;
    }

    public String displayName() {
        return displayName;
    }

    public List<LegSpec> legs() {
        return legs;
    }

    public SettlementSpec settlement() {
        return settlement;
    }

    public Map<String, Object> attributes() {
        return attributes;
    }
}
