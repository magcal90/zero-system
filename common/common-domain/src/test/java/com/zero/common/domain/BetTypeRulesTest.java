package com.zero.common.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

        assertEquals(0, rules.unitPrice().orElseThrow().compareTo(new BigDecimal("5")));
        assertEquals(4, rules.minStarters().orElseThrow());
        assertFalse(rules.minStartersPerLeg().isPresent());
        assertEquals("refund", rules.nonStarterHandling().orElseThrow());
        assertEquals("split_among_tied_winners", rules.deadHeatHandling().orElseThrow());
        assertFalse(rules.carryForwardOnNoWinners());
        assertEquals(List.of("first_second", "first_third"), rules.fallbackOrder().orElseThrow());
        assertEquals("void_pool", rules.insufficientFinishersRule().orElseThrow());
        assertTrue(rules.insufficientFinishersByLeg().isEmpty());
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

        assertEquals(0, rules.unitPrice().orElseThrow().compareTo(new BigDecimal("2")));
        assertFalse(rules.minStarters().isPresent());
        assertEquals(4, rules.minStartersPerLeg().orElseThrow());
        assertEquals(3, rules.legCount().orElseThrow());
        assertTrue(rules.carryForwardOnNoWinners());
        assertEquals("substitute_favourite", rules.nonStarterHandling().orElseThrow());
        assertEquals("expand_three_runner_sets_per_leg", rules.deadHeatHandling().orElseThrow());
        assertFalse(rules.insufficientFinishersRule().isPresent());
        assertEquals("carry_forward_jackpot_if_less_than_three_finishers",
                rules.insufficientFinishersByLeg().get("perLeg"));
        Map<String, String> voidLegPolicy = rules.voidLegPolicy().orElseThrow();
        assertEquals("settle_remaining_two", voidLegPolicy.get("oneLegVoid"));
        assertEquals("settle_remaining_one", voidLegPolicy.get("twoLegsVoid"));
        assertEquals("refund_pool", voidLegPolicy.get("allLegsVoid"));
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

        assertEquals(0, rules.unitPrice().orElseThrow().compareTo(new BigDecimal("5")));
        BetTypeRules.RollRules rollRules = rules.rollRules().orElseThrow();
        assertEquals(2, rollRules.minLegs().orElseThrow());
        assertEquals(6, rollRules.maxLegs().orElseThrow());
        assertEquals(List.of("WIN", "PLACE"), rollRules.underlyingPools().orElseThrow());
        assertTrue(rollRules.winningsRollForward());
        assertEquals("all_legs_must_win", rollRules.settlementDependency().orElseThrow());
        assertEquals("roll_refunds_forward", rules.nonStarterHandling().orElseThrow());
        assertEquals("inherit_underlying_pool", rules.deadHeatHandling().orElseThrow());
    }
}
