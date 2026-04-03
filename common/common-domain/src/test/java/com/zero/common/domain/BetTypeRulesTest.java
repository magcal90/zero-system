package com.zero.common.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class BetTypeRulesTest {

    @Test
    void parsesFlatAttributes() {
        BetTypeSpec spec = new BetTypeSpec(
                "WIN",
                "Win",
                List.of(new LegSpec("primary", 1, true, List.of("SINGLE"))),
                new SettlementSpec("ORDERED_EQUALS_TOP_N", new BigDecimal("0.18"), List.of("first")),
                Map.of(
                        "unitPrice", 5,
                        "minStarters", 4,
                        "nonStarterHandling", "refund",
                        "deadHeatHandling", "split_among_tied_winners",
                        "carryForwardOnNoWinners", false,
                        "fallbackOrder", List.of("first_second", "first_third"),
                        "insufficientFinishers", "void_pool"
                )
        );

        BetTypeRules rules = BetTypeRules.from(spec);

        assertThat(rules.unitPrice().orElseThrow().compareTo(new BigDecimal("5"))).isEqualTo(0);
        assertThat(rules.minStarters().orElseThrow()).isEqualTo(4);
        assertThat(rules.minStartersPerLeg().isPresent()).isFalse();
        assertThat(rules.nonStarterHandling().orElseThrow()).isEqualTo("refund");
        assertThat(rules.deadHeatHandling().orElseThrow()).isEqualTo("split_among_tied_winners");
        assertThat(rules.carryForwardOnNoWinners()).isFalse();
        assertThat(rules.fallbackOrder().orElseThrow()).isEqualTo(List.of("first_second", "first_third"));
        assertThat(rules.insufficientFinishersRule().orElseThrow()).isEqualTo("void_pool");
        assertThat(rules.insufficientFinishersByLeg().isEmpty()).isTrue();
    }

    @Test
    void parsesNestedAttributesForMultiLegPools() {
        BetTypeSpec spec = new BetTypeSpec(
                "TRIPLE_TRIO",
                "Triple Trio",
                List.of(new LegSpec("leg-1", 1, false, List.of("BOX")),
                        new LegSpec("leg-2", 1, false, List.of("BOX")),
                        new LegSpec("leg-3", 1, false, List.of("BOX"))),
                new SettlementSpec("SET_EQUALS_TOP_N", new BigDecimal("0.25"), List.of("topThreePerLeg")),
                Map.of(
                        "unitPrice", 2,
                        "minStarters", Map.of("perLeg", 4),
                        "legCount", 3,
                        "nonStarterHandling", "substitute_favourite",
                        "deadHeatHandling", "expand_three_runner_sets_per_leg",
                        "carryForwardOnNoWinners", true,
                        "insufficientFinishers", Map.of("perLeg", "carry_forward_jackpot_if_less_than_three_finishers"),
                        "voidLegPolicy", Map.of(
                                "oneLegVoid", "settle_remaining_two",
                                "twoLegsVoid", "settle_remaining_one",
                                "allLegsVoid", "refund_pool"
                        )
                )
        );

        BetTypeRules rules = BetTypeRules.from(spec);

        assertThat(rules.unitPrice().orElseThrow().compareTo(new BigDecimal("2"))).isEqualTo(0);
        assertThat(rules.minStarters().isPresent()).isFalse();
        assertThat(rules.minStartersPerLeg().orElseThrow()).isEqualTo(4);
        assertThat(rules.legCount().orElseThrow()).isEqualTo(3);
        assertThat(rules.carryForwardOnNoWinners()).isTrue();
        assertThat(rules.nonStarterHandling().orElseThrow()).isEqualTo("substitute_favourite");
        assertThat(rules.deadHeatHandling().orElseThrow()).isEqualTo("expand_three_runner_sets_per_leg");
        assertThat(rules.insufficientFinishersRule().isPresent()).isFalse();
        assertThat(rules.insufficientFinishersByLeg().get("perLeg")).isEqualTo("carry_forward_jackpot_if_less_than_three_finishers");
        Map<String, String> voidLegPolicy = rules.voidLegPolicy().orElseThrow();
        assertThat(voidLegPolicy.get("oneLegVoid")).isEqualTo("settle_remaining_two");
        assertThat(voidLegPolicy.get("twoLegsVoid")).isEqualTo("settle_remaining_one");
        assertThat(voidLegPolicy.get("allLegsVoid")).isEqualTo("refund_pool");
    }

    @Test
    void parsesRollSpecificAttributes() {
        BetTypeSpec spec = new BetTypeSpec(
                "ROLL",
                "Roll",
                List.of(new LegSpec("sequence", 1, true, List.of("SINGLE"))),
                new SettlementSpec("ROLLED_WIN", new BigDecimal("0.25"), List.of("allLegsWin")),
                Map.of(
                        "unitPrice", 5,
                        "legLimits", Map.of("min", 2, "max", 6),
                        "underlyingPools", List.of("WIN", "PLACE"),
                        "winningsRollForward", true,
                        "settlementDependency", "all_legs_must_win",
                        "nonStarterHandling", "roll_refunds_forward",
                        "deadHeatHandling", "inherit_underlying_pool"
                )
        );

        BetTypeRules rules = BetTypeRules.from(spec);

        assertThat(rules.unitPrice().orElseThrow().compareTo(new BigDecimal("5"))).isEqualTo(0);
        BetTypeRules.RollRules rollRules = rules.rollRules().orElseThrow();
        assertThat(rollRules.minLegs().orElseThrow()).isEqualTo(2);
        assertThat(rollRules.maxLegs().orElseThrow()).isEqualTo(6);
        assertThat(rollRules.underlyingPools().orElseThrow()).isEqualTo(List.of("WIN", "PLACE"));
        assertThat(rollRules.winningsRollForward()).isTrue();
        assertThat(rollRules.settlementDependency().orElseThrow()).isEqualTo("all_legs_must_win");
        assertThat(rules.nonStarterHandling().orElseThrow()).isEqualTo("roll_refunds_forward");
        assertThat(rules.deadHeatHandling().orElseThrow()).isEqualTo("inherit_underlying_pool");
    }
}
