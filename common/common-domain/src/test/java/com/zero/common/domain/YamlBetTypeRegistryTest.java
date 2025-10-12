package com.zero.common.domain;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class YamlBetTypeRegistryTest {

    @Test
    void loadsListStructuredYaml() throws IOException {
        YamlBetTypeRegistry registry = new YamlBetTypeRegistry();

        registry.load("/fixtures/bet-types-list.yaml");

        BetTypeSpec spec = registry.findByCode("WIN").orElseThrow();
        assertEquals("Win Pool", spec.displayName());

        List<LegSpec> legs = spec.legs();
        assertEquals(1, legs.size());
        LegSpec primary = legs.get(0);
        assertEquals("primary", primary.name());
        assertTrue(primary.ordered());
        assertEquals(1, primary.selectionsRequired());
        assertEquals(List.of("SIMPLE"), primary.allowedSelectionMethods());

        SettlementSpec settlement = spec.settlement();
        assertEquals("ORDERED_EQUALS_TOP_N", settlement.strategy());
        assertEquals(0, settlement.commissionRate().compareTo(new BigDecimal("0.18")));
        assertEquals(List.of("first"), settlement.winningConditions());

        Map<String, Object> attributes = spec.attributes();
        assertEquals(List.of("SIMPLE", "BOX"), attributes.get("selectionFormats"));
        assertEquals("UNION_MASK", attributes.get("storage"));
    }

    @Test
    void loadsMapStructuredYaml() throws IOException {
        YamlBetTypeRegistry registry = new YamlBetTypeRegistry();

        registry.load("/fixtures/bet-types-map.yaml");

        BetTypeSpec spec = registry.findByCode("TRI").orElseThrow();
        assertEquals("Trio", spec.displayName());

        List<LegSpec> legs = spec.legs();
        assertEquals(1, legs.size());
        LegSpec defaultLeg = legs.get(0);
        assertEquals("leg-1", defaultLeg.name());
        assertFalse(defaultLeg.ordered());
        assertEquals(1, defaultLeg.selectionsRequired());
        assertEquals(List.of("BOX", "SIMPLE"), defaultLeg.allowedSelectionMethods());

        SettlementSpec settlement = spec.settlement();
        assertEquals("SET_EQUALS_TOP_N", settlement.strategy());
        assertEquals(0, settlement.commissionRate().compareTo(new BigDecimal("0.30")));
        assertEquals(List.of("topThree"), settlement.winningConditions());

        Map<String, Object> attributes = spec.attributes();
        assertEquals(List.of("BOX", "SIMPLE"), attributes.get("selectionFormats"));
        assertEquals("UNION_MASK", attributes.get("storage"));
    }
}
