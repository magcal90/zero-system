package com.zero.common.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class YamlBetTypeRegistryTest {

    @Test
    void loadsListStructuredYaml() throws Exception {
        YamlBetTypeRegistry registry = new YamlBetTypeRegistry();

        registry.load("/fixtures/bet-types-list.yaml");

        BetTypeSpec spec = registry.findByCode("WIN").orElseThrow();
        assertThat(spec.displayName()).isEqualTo("Win Pool");

        List<LegSpec> legs = spec.legs();
        assertThat(legs.size()).isEqualTo(1);
        LegSpec primary = legs.get(0);
        assertThat(primary.name()).isEqualTo("primary");
        assertThat(primary.ordered()).isTrue();
        assertThat(primary.selectionsRequired()).isEqualTo(1);
        assertThat(primary.allowedSelectionMethods()).isEqualTo(List.of("SIMPLE"));

        SettlementSpec settlement = spec.settlement();
        assertThat(settlement.strategy()).isEqualTo("ORDERED_EQUALS_TOP_N");
        assertThat(settlement.commissionRate().compareTo(new BigDecimal("0.18"))).isEqualTo(0);
        assertThat(settlement.winningConditions()).isEqualTo(List.of("first"));

        Map<String, Object> attributes = spec.attributes();
        assertThat(attributes.get("selectionFormats")).isEqualTo(List.of("SIMPLE", "BOX"));
        assertThat(attributes.get("storage")).isEqualTo("UNION_MASK");
    }

    @Test
    void loadsMapStructuredYaml() throws Exception {
        YamlBetTypeRegistry registry = new YamlBetTypeRegistry();

        registry.load("/fixtures/bet-types-map.yaml");

        BetTypeSpec spec = registry.findByCode("TRI").orElseThrow();
        assertThat(spec.displayName()).isEqualTo("Trio");

        List<LegSpec> legs = spec.legs();
        assertThat(legs.size()).isEqualTo(1);
        LegSpec defaultLeg = legs.get(0);
        assertThat(defaultLeg.name()).isEqualTo("leg-1");
        assertThat(defaultLeg.ordered()).isFalse();
        assertThat(defaultLeg.selectionsRequired()).isEqualTo(1);
        assertThat(defaultLeg.allowedSelectionMethods()).isEqualTo(List.of("BOX", "SIMPLE"));

        SettlementSpec settlement = spec.settlement();
        assertThat(settlement.strategy()).isEqualTo("SET_EQUALS_TOP_N");
        assertThat(settlement.commissionRate().compareTo(new BigDecimal("0.30"))).isEqualTo(0);
        assertThat(settlement.winningConditions()).isEqualTo(List.of("topThree"));

        Map<String, Object> attributes = spec.attributes();
        assertThat(attributes.get("selectionFormats")).isEqualTo(List.of("BOX", "SIMPLE"));
        assertThat(attributes.get("storage")).isEqualTo("UNION_MASK");
    }
}
