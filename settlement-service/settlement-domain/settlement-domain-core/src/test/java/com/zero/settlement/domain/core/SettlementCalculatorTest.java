package com.zero.settlement.domain.core;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SettlementCalculatorTest {

    private final SettlementCalculator calculator = new SettlementCalculator();

    @Test
    void paysWinningBetsUsingDividends() {
        List<SettlementBet> bets = List.of(
                new SettlementBet("bet-1", "ticket-1", "acct-1", "pool-1", 1, new BigDecimal("10.00"), "HKD"),
                new SettlementBet("bet-2", "ticket-2", "acct-2", "pool-1", 3, new BigDecimal("5.00"), "HKD")
        );
        Map<Integer, BigDecimal> dividends = Map.of(
                1, new BigDecimal("12.30")
        );

        SettlementComputation computation = calculator.settle(bets, dividends, Instant.parse("2025-01-01T00:00:00Z"));

        assertThat(computation.totalPayout()).isEqualByComparingTo("123.00");
        assertThat(computation.outcomes()).hasSize(2);
        assertThat(computation.outcomes().get(0).status()).isEqualTo(com.zero.common.domain.events.bets.BetSettlementStatus.WON);
        assertThat(computation.outcomes().get(1).status()).isEqualTo(com.zero.common.domain.events.bets.BetSettlementStatus.LOST);
    }
}
