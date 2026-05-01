package com.zero.settlement.domain.core;

import com.zero.common.domain.bets.CanonicalSelectionRef;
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
                new SettlementBet("bet-1", "ticket-1", "acct-1", null, "pool-1", 1, "WIN:1", new BigDecimal("10.00"), "HKD", "WALLET_ACCOUNT", "RECTIFIABLE", false, null, null),
                new SettlementBet("bet-2", "ticket-2", "acct-2", null, "pool-1", 3, "WIN:3", new BigDecimal("5.00"), "HKD", "WALLET_ACCOUNT", "RECTIFIABLE", false, null, null)
        );
        Map<CanonicalSelectionRef, BigDecimal> selectionRefDividends = Map.of(
                bets.get(0).selectionRef(), new BigDecimal("12.30")
        );

        SettlementComputation computation = calculator.settle(
                bets,
                Map.of(),
                selectionRefDividends,
                Instant.parse("2025-01-01T00:00:00Z")
        );

        assertThat(computation.totalPayout()).isEqualByComparingTo("123.00");
        assertThat(computation.outcomes()).hasSize(2);
        assertThat(computation.outcomes().get(0).status()).isEqualTo(com.zero.common.domain.events.bets.BetSettlementStatus.WON);
        assertThat(computation.outcomes().get(1).status()).isEqualTo(com.zero.common.domain.events.bets.BetSettlementStatus.LOST);
    }

    @Test
    void prefersSelectionRefDividendWhenAvailable() {
        CanonicalSelectionRef selectionRef = new CanonicalSelectionRef(1L, 4L, 2L, 0L, true);
        SettlementBet bet = new SettlementBet(
                "bet-tce-1",
                "ticket-tce-1",
                "acct-tce-1",
                null,
                "pool-tce-1",
                99,
                "TIERCE:1-3-2",
                selectionRef,
                new BigDecimal("10.00"),
                "HKD",
                "WALLET_ACCOUNT",
                "RECTIFIABLE",
                false,
                null,
                null
        );

        SettlementComputation computation = calculator.settle(
                List.of(bet),
                Map.of(99, new BigDecimal("1.00")),
                Map.of(selectionRef, new BigDecimal("6.00")),
                Instant.parse("2025-01-01T00:00:00Z")
        );

        assertThat(computation.outcomes().getFirst().payout()).isEqualByComparingTo("60.00");
    }

    @Test
    void doesNotFallbackToIndexDividendWhenSelectionRefExistsWithoutSelectionRefDividend() {
        CanonicalSelectionRef selectionRef = new CanonicalSelectionRef(1L, 4L, 2L, 0L, true);
        SettlementBet bet = new SettlementBet(
                "bet-tce-2",
                "ticket-tce-2",
                "acct-tce-2",
                null,
                "pool-tce-2",
                7,
                "TIERCE:1-3-2",
                selectionRef,
                new BigDecimal("10.00"),
                "HKD",
                "WALLET_ACCOUNT",
                "RECTIFIABLE",
                false,
                null,
                null
        );

        SettlementComputation computation = calculator.settle(
                List.of(bet),
                Map.of(7, new BigDecimal("9.00")),
                Map.of(),
                Instant.parse("2025-01-01T00:00:00Z")
        );

        BetSettlementOutcome outcome = computation.outcomes().getFirst();
        assertThat(outcome.status()).isEqualTo(com.zero.common.domain.events.bets.BetSettlementStatus.LOST);
        assertThat(outcome.payout()).isEqualByComparingTo("0.00");
        assertThat(outcome.refund()).isEqualByComparingTo("0.00");
    }

    @Test
    void derivesSelectionRefFromSelectionKey() {
        SettlementBet bet = new SettlementBet(
                "bet-fct-1",
                "ticket-fct-1",
                "acct-fct-1",
                null,
                "pool-fct-1",
                -1,
                "FORECAST:1,3",
                new BigDecimal("10.00"),
                "HKD",
                "WALLET_ACCOUNT",
                "RECTIFIABLE",
                false,
                null,
                null
        );

        SettlementComputation computation = calculator.settle(
                List.of(bet),
                Map.of(),
                Map.of(new CanonicalSelectionRef(5L, 0L, 0L, 0L, false), new BigDecimal("3.00")),
                Instant.parse("2025-01-01T00:00:00Z")
        );

        assertThat(bet.selectionRef()).isEqualTo(new CanonicalSelectionRef(5L, 0L, 0L, 0L, false));
        assertThat(computation.outcomes().getFirst().payout()).isEqualByComparingTo("30.00");
    }

    @Test
    void doesNotUseIndexDividendWhenSelectionRefAbsent() {
        SettlementBet bet = new SettlementBet(
                "bet-legacy-1",
                "ticket-legacy-1",
                "acct-legacy-1",
                null,
                "pool-legacy-1",
                5,
                (String) null,
                null,
                new BigDecimal("10.00"),
                "HKD",
                "WALLET_ACCOUNT",
                "RECTIFIABLE",
                false,
                null,
                null
        );

        SettlementComputation computation = calculator.settle(
                List.of(bet),
                Map.of(5, new BigDecimal("4.00")),
                Map.of(),
                Instant.parse("2025-01-01T00:00:00Z")
        );

        BetSettlementOutcome outcome = computation.outcomes().getFirst();
        assertThat(outcome.status()).isEqualTo(com.zero.common.domain.events.bets.BetSettlementStatus.LOST);
        assertThat(outcome.payout()).isEqualByComparingTo("0.00");
        assertThat(outcome.refund()).isEqualByComparingTo("0.00");
    }

    @Test
    void doesNotUseIndexDividendWhenSelectionKeyExistsButSelectionRefIsAbsent() {
        SettlementBet bet = new SettlementBet(
                "bet-modern-key-1",
                "ticket-modern-key-1",
                "acct-modern-key-1",
                null,
                "pool-modern-key-1",
                5,
                "UNRESOLVABLE:1-2",
                null,
                new BigDecimal("10.00"),
                "HKD",
                "WALLET_ACCOUNT",
                "RECTIFIABLE",
                false,
                null,
                null
        );

        SettlementComputation computation = calculator.settle(
                List.of(bet),
                Map.of(5, new BigDecimal("4.00")),
                Map.of(),
                Instant.parse("2025-01-01T00:00:00Z")
        );

        BetSettlementOutcome outcome = computation.outcomes().getFirst();
        assertThat(outcome.status()).isEqualTo(com.zero.common.domain.events.bets.BetSettlementStatus.LOST);
        assertThat(outcome.payout()).isEqualByComparingTo("0.00");
        assertThat(outcome.refund()).isEqualByComparingTo("0.00");
    }

    @Test
    void refundsWhenSelectionIndexUnavailable() {
        SettlementBet ambiguousBet = new SettlementBet(
                "bet-3",
                "ticket-3",
                "acct-3",
                null,
                "pool-1",
                -1,
                new BigDecimal("12.50"),
                "HKD",
                "WALLET_ACCOUNT",
                "RECTIFIABLE",
                false,
                null,
                null
        );

        SettlementComputation computation = calculator.settle(
                List.of(ambiguousBet),
                Map.of(),
                Instant.parse("2025-01-01T00:00:00Z")
        );

        assertThat(computation.outcomes()).hasSize(1);
        BetSettlementOutcome outcome = computation.outcomes().getFirst();
        assertThat(outcome.status()).isEqualTo(com.zero.common.domain.events.bets.BetSettlementStatus.REFUNDED);
        assertThat(outcome.refund()).isEqualByComparingTo("12.50");
        assertThat(outcome.payout()).isEqualByComparingTo("0.00");
    }

    @Test
    void refundsWhenDividendIsZero() {
        SettlementBet bet = new SettlementBet(
                "bet-4",
                "ticket-4",
                "acct-4",
                null,
                "pool-1",
                8,
                "WIN:8",
                new BigDecimal("7.00"),
                "HKD",
                "WALLET_ACCOUNT",
                "RECTIFIABLE",
                false,
                null,
                null
        );

        SettlementComputation computation = calculator.settle(
                List.of(bet),
                Map.of(),
                Map.of(bet.selectionRef(), BigDecimal.ZERO),
                Instant.parse("2025-01-01T00:00:00Z")
        );

        assertThat(computation.outcomes()).hasSize(1);
        BetSettlementOutcome outcome = computation.outcomes().getFirst();
        assertThat(outcome.status()).isEqualTo(com.zero.common.domain.events.bets.BetSettlementStatus.REFUNDED);
        assertThat(outcome.refund()).isEqualByComparingTo("7.00");
        assertThat(outcome.payout()).isEqualByComparingTo("0.00");
    }

    @Test
    void roundsPayoutToMinorUnitsUsingHalfUp() {
        List<SettlementBet> bets = List.of(
                new SettlementBet("bet-5", "ticket-5", "acct-5", null, "pool-2", 1, "WIN:1", new BigDecimal("1.00"), "HKD", "WALLET_ACCOUNT", "RECTIFIABLE", false, null, null)
        );
        SettlementComputation computation = calculator.settle(
                bets,
                Map.of(),
                Map.of(bets.getFirst().selectionRef(), new BigDecimal("1.005")),
                Instant.parse("2025-01-01T00:00:00Z")
        );

        assertThat(computation.totalPayout()).isEqualByComparingTo("1.01");
        assertThat(computation.outcomes().getFirst().payout()).isEqualByComparingTo("1.01");
    }

    @Test
    void appliesConfiguredMinimumDividendWhenDeclaredDividendIsBelowFloor() {
        SettlementCalculator calculatorWithMinimum = new SettlementCalculator(new BigDecimal("1.00"));
        List<SettlementBet> bets = List.of(
                new SettlementBet("bet-6", "ticket-6", "acct-6", null, "pool-3", 1, "WIN:1", new BigDecimal("3.00"), "HKD", "WALLET_ACCOUNT", "RECTIFIABLE", false, null, null)
        );
        SettlementComputation computation = calculatorWithMinimum.settle(
                bets,
                Map.of(),
                Map.of(bets.getFirst().selectionRef(), new BigDecimal("0.40")),
                Instant.parse("2025-01-01T00:00:00Z")
        );

        assertThat(computation.totalPayout()).isEqualByComparingTo("3.00");
        assertThat(computation.outcomes().getFirst().payout()).isEqualByComparingTo("3.00");
        assertThat(computation.outcomes().getFirst().status()).isEqualTo(com.zero.common.domain.events.bets.BetSettlementStatus.WON);
    }
}
