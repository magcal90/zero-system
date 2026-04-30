package com.zero.settlement.domain.application.service;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.SelectionIndexResolver;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.CanonicalSelectionRef;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.bets.BetSettledData;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.common.domain.events.settlement.LegSettledData;
import com.zero.common.domain.events.settlement.BetAdjustmentComputedData;
import com.zero.common.domain.events.settlement.SettlementCompletedData;
import com.zero.settlement.domain.application.service.model.SettledBetBasis;
import com.zero.settlement.domain.core.PlaceForecastDeadHeatTable;
import com.zero.settlement.domain.core.BetSettlementOutcome;
import com.zero.settlement.domain.core.SettlementBet;
import com.zero.settlement.domain.core.SettlementCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SettlementProcessingServiceTest {

    private InMemorySettlementRepository repository;
    private RecordingSettlementEventGateway eventGateway;
    private RecordingWalletSettlementGateway walletGateway;
    private SettlementProcessingService service;

    @BeforeEach
    void setUp() {
        repository = new InMemorySettlementRepository();
        eventGateway = new RecordingSettlementEventGateway();
        walletGateway = new RecordingWalletSettlementGateway();
        service = new SettlementProcessingService(
                repository,
                eventGateway,
                walletGateway,
                new SettlementCalculator(),
                PlaceForecastDeadHeatTable.loadDefault(),
                Clock.systemUTC()
        );
    }

    @Test
    void recordsBetAndSettlesWithDividend() {
        BetPlacedData betPlaced = new BetPlacedData(
                "ticket-1",
                "bet-1",
                "acct-1",
                "pool-1",
                new BetSelection(BetPoolType.WIN, SelectionFormat.SIMPLE, List.of(1L), null, Map.of("runner", "1")),
                new BigDecimal("10.00"),
                "HKD",
                "ONLINE",
                "ACCEPTED",
                Instant.parse("2025-01-01T00:00:00Z")
        );
        service.recordBet(betPlaced);

        DividendDeclaredData dividend = new DividendDeclaredData(
                "pool-1",
                "race-1",
                Instant.parse("2025-01-01T00:05:00Z"),
                Map.of(1, new BigDecimal("12.00")),
                List.of(new DividendDeclaredData.SelectionDividend("WIN:1", new BigDecimal("12.00"))),
                "rules-v1",
                "WHOLE_DOLLAR_DOWN",
                "HKD",
                BigDecimal.ZERO,
                false,
                1,
                1,
                0
        );

        service.settle(dividend);

        assertThat(repository.savedBets).isEmpty();
        assertThat(repository.recordedOutcomes).hasSize(1);
        assertThat(eventGateway.betSettledEvents).hasSize(1);
        assertThat(eventGateway.settlementCompletedEvents).hasSize(1);
        BetSettledData payload = eventGateway.betSettledEvents.get(0).payload();
        assertThat(payload.payoutAmount()).isEqualByComparingTo("120.00");
        assertThat(payload.selectionKey()).isEqualTo("WIN:1");
        assertThat(payload.selectionMask1()).isEqualTo(1L);
        assertThat(eventGateway.betSettledEvents.get(0).correlationId()).isEqualTo("ticket-1");
        assertThat(walletGateway.payoutRequests).hasSize(1);
        assertThat(walletGateway.refundRequests).isEmpty();
    }

    @Test
    void recordsBetFromPoolRegistration() {
        CanonicalSelectionRef selectionRef = new CanonicalSelectionRef(1L, 2L, 4L, 0L, true);
        BetRegisteredData registered = BetRegisteredData.withSelectionRef(
                "bet-42",
                "ticket-42",
                "pool-42",
                "acct-42",
                new BigDecimal("12.50"),
                1,
                "TIERCE:1-2-3",
                selectionRef,
                new BigDecimal("125.00"),
                new BigDecimal("115.00"),
                "HKD",
                Instant.parse("2025-01-01T02:00:00Z")
        );

        service.recordRegisteredBet(registered, "corr-registered-42");

        assertThat(repository.savedBets)
                .extracting(SettlementBet::betId)
                .contains("bet-42");
        SettlementBet stored = repository.savedBets.getFirst();
        assertThat(stored.selectionIndex()).isEqualTo(-1);
        assertThat(stored.selectionKey()).isEqualTo("TIERCE:1-2-3");
        assertThat(stored.selectionRef()).isEqualTo(selectionRef);
        assertThat(stored.stake()).isEqualByComparingTo("12.50");
        assertThat(stored.correlationId()).isEqualTo("corr-registered-42");
    }

    @Test
    void recordsSingleCombinationExoticBetWithoutPersistingSelectionIndex() {
        BetPlacedData betPlaced = new BetPlacedData(
                "ticket-tce-1",
                "bet-tce-1",
                "acct-tce-1",
                "pool-tce-1",
                new BetSelection(BetPoolType.TIERCE, SelectionFormat.SIMPLE, List.of(1L, 2L, 4L), null, Map.of()),
                new BigDecimal("10.00"),
                "HKD",
                "ONLINE",
                "ACCEPTED",
                Instant.parse("2025-01-01T00:00:00Z")
        );

        service.recordBet(betPlaced, "corr-tce-1");

        SettlementBet stored = repository.savedBets.getFirst();
        assertThat(stored.selectionKey()).isEqualTo("TIERCE:1-2-3");
        assertThat(stored.selectionIndex()).isEqualTo(-1);
        assertThat(stored.correlationId()).isEqualTo("corr-tce-1");
    }

    @Test
    void recordsAndSettlesExpandedMultiRunnerWinBet() {
        BetPlacedData betPlaced = new BetPlacedData(
                "ticket-win-box-1",
                "bet-win-box-1",
                "acct-win-box-1",
                "pool-win-box-1",
                new BetSelection(BetPoolType.WIN, SelectionFormat.SIMPLE, List.of(0b111L), null, Map.of()),
                new BigDecimal("30.00"),
                "HKD",
                "ONLINE",
                "ACCEPTED",
                Instant.parse("2025-01-01T00:00:00Z")
        );

        service.recordBet(betPlaced, "corr-win-box-1");

        assertThat(repository.savedBets)
                .extracting(SettlementBet::betId)
                .containsExactly(
                        "bet-win-box-1::WIN:1",
                        "bet-win-box-1::WIN:2",
                        "bet-win-box-1::WIN:3"
                );
        assertThat(repository.savedBets)
                .extracting(SettlementBet::stake)
                .allSatisfy(stake -> assertThat(stake).isEqualByComparingTo("10.000000"));
        assertThat(repository.savedBets)
                .extracting(SettlementBet::selectionKey)
                .containsExactly("WIN:1", "WIN:2", "WIN:3");

        service.settle(new DividendDeclaredData(
                "pool-win-box-1",
                "race-win-box-1",
                Instant.parse("2025-01-01T00:05:00Z"),
                Map.of(2, new BigDecimal("12.00")),
                List.of(new DividendDeclaredData.SelectionDividend("WIN:2", new BigDecimal("12.00"))),
                "rules-v1",
                "WHOLE_DOLLAR_DOWN",
                "HKD",
                BigDecimal.ZERO,
                false,
                1,
                1,
                0
        ));

        assertThat(repository.recordedOutcomes).hasSize(3);
        assertThat(repository.recordedOutcomes)
                .filteredOn(outcome -> outcome.betId().equals("bet-win-box-1::WIN:2"))
                .singleElement()
                .satisfies(outcome -> assertThat(outcome.payout()).isEqualByComparingTo("120.00"));
        assertThat(repository.lastSummary.totalPayout()).isEqualByComparingTo("120.00");
    }

    @Test
    void settlesForecastBoxAgainstUnorderedWinnerKey() {
        BetPlacedData betPlaced = new BetPlacedData(
                "ticket-fct-box-1",
                "bet-fct-box-1",
                "acct-fct-box-1",
                "pool-fct-box-1",
                new BetSelection(BetPoolType.FORECAST, SelectionFormat.BOX, List.of(0b111L, 0b111L), null, Map.of()),
                new BigDecimal("30.00"),
                "HKD",
                "ONLINE",
                "ACCEPTED",
                Instant.parse("2025-01-01T00:00:00Z")
        );

        service.recordBet(betPlaced, "corr-fct-box-1");

        assertThat(repository.savedBets)
                .extracting(SettlementBet::selectionKey)
                .containsExactly("FORECAST:1,2", "FORECAST:1,3", "FORECAST:2,3");
        assertThat(repository.savedBets)
                .extracting(SettlementBet::selectionRef)
                .containsExactly(
                        new CanonicalSelectionRef(3L, 0L, 0L, 0L, false),
                        new CanonicalSelectionRef(5L, 0L, 0L, 0L, false),
                        new CanonicalSelectionRef(6L, 0L, 0L, 0L, false)
                );

        service.settle(new DividendDeclaredData(
                "pool-fct-box-1",
                "race-fct-box-1",
                Instant.parse("2025-01-01T00:05:00Z"),
                Map.of(),
                List.of(new DividendDeclaredData.SelectionDividend("FORECAST:1,2", new BigDecimal("15.00"))),
                "rules-v1",
                "WHOLE_DOLLAR_DOWN",
                "HKD",
                BigDecimal.ZERO,
                false,
                1,
                1,
                0
        ));

        assertThat(repository.recordedOutcomes)
                .filteredOn(outcome -> outcome.betId().equals("bet-fct-box-1::FORECAST:1,2"))
                .singleElement()
                .satisfies(outcome -> assertThat(outcome.payout()).isEqualByComparingTo("150.00"));
        assertThat(repository.lastSummary.totalPayout()).isEqualByComparingTo("150.00");
    }

    @Test
    void settlesTierceOnlyForExactOrderSelectionKey() {
        BetPlacedData betPlaced = new BetPlacedData(
                "ticket-tce-box-1",
                "bet-tce-box-1",
                "acct-tce-box-1",
                "pool-tce-box-1",
                new BetSelection(BetPoolType.TIERCE, SelectionFormat.BOX, List.of(0b111L, 0b111L, 0b111L), null, Map.of()),
                new BigDecimal("60.00"),
                "HKD",
                "ONLINE",
                "ACCEPTED",
                Instant.parse("2025-01-01T00:00:00Z")
        );

        service.recordBet(betPlaced, "corr-tce-box-1");

        assertThat(repository.savedBets)
                .extracting(SettlementBet::selectionKey)
                .contains(
                        "TIERCE:1-2-3",
                        "TIERCE:1-3-2",
                        "TIERCE:2-1-3",
                        "TIERCE:2-3-1",
                        "TIERCE:3-1-2",
                        "TIERCE:3-2-1"
                );
        assertThat(repository.savedBets)
                .extracting(SettlementBet::selectionRef)
                .contains(
                        new CanonicalSelectionRef(1L, 2L, 4L, 0L, true),
                        new CanonicalSelectionRef(1L, 4L, 2L, 0L, true),
                        new CanonicalSelectionRef(2L, 1L, 4L, 0L, true),
                        new CanonicalSelectionRef(2L, 4L, 1L, 0L, true),
                        new CanonicalSelectionRef(4L, 1L, 2L, 0L, true),
                        new CanonicalSelectionRef(4L, 2L, 1L, 0L, true)
                );

        service.settle(new DividendDeclaredData(
                "pool-tce-box-1",
                "race-tce-box-1",
                Instant.parse("2025-01-01T00:05:00Z"),
                Map.of(),
                List.of(new DividendDeclaredData.SelectionDividend("TIERCE:1-2-3", new BigDecimal("20.00"))),
                "rules-v1",
                "WHOLE_DOLLAR_DOWN",
                "HKD",
                BigDecimal.ZERO,
                false,
                1,
                1,
                0
        ));

        assertThat(repository.recordedOutcomes)
                .filteredOn(outcome -> outcome.betId().equals("bet-tce-box-1::TIERCE:1-2-3"))
                .singleElement()
                .satisfies(outcome -> assertThat(outcome.payout()).isEqualByComparingTo("200.00"));
        assertThat(repository.lastSummary.totalPayout()).isEqualByComparingTo("200.00");
    }

    @Test
    void settlesUsingSelectionMaskDividendsWhenLegacyIndexMapIsEmpty() {
        BetPlacedData betPlaced = new BetPlacedData(
                "ticket-tce-mask-1",
                "bet-tce-mask-1",
                "acct-tce-mask-1",
                "pool-tce-mask-1",
                new BetSelection(BetPoolType.TIERCE, SelectionFormat.SIMPLE, List.of(1L, 2L, 4L), null, Map.of()),
                new BigDecimal("10.00"),
                "HKD",
                "ONLINE",
                "ACCEPTED",
                Instant.parse("2025-01-01T00:00:00Z")
        );
        service.recordBet(betPlaced, "corr-tce-mask-1");

        CanonicalSelectionRef winnerRef = new CanonicalSelectionRef(1L, 2L, 4L, 0L, true);
        service.settle(new DividendDeclaredData(
                "pool-tce-mask-1",
                "race-tce-mask-1",
                Instant.parse("2025-01-01T00:05:00Z"),
                Map.of(),
                List.of(DividendDeclaredData.SelectionDividend.fromSelectionRef("TIERCE:1-2-3", winnerRef, new BigDecimal("20.00"))),
                "rules-v1",
                "WHOLE_DOLLAR_DOWN",
                "HKD",
                BigDecimal.ZERO,
                false,
                1,
                1,
                0
        ));

        assertThat(repository.recordedOutcomes)
                .filteredOn(outcome -> outcome.betId().equals("bet-tce-mask-1"))
                .singleElement()
                .satisfies(outcome -> assertThat(outcome.payout()).isEqualByComparingTo("200.00"));
        assertThat(repository.lastSummary.totalPayout()).isEqualByComparingTo("200.00");
    }

    @Test
    void settlementWalletInstructionPreservesRegisteredCorrelationId() {
        BetRegisteredData registered = new BetRegisteredData(
                "bet-corr-1",
                "ticket-corr-1",
                "pool-corr-1",
                "acct-corr-1",
                new BigDecimal("10.00"),
                1,
                "WIN:1",
                new BigDecimal("100.00"),
                new BigDecimal("50.00"),
                "HKD",
                Instant.parse("2025-01-01T02:00:00Z")
        );
        service.recordRegisteredBet(registered, "online-sale-req-corr-1");

        service.settle(new DividendDeclaredData(
                "pool-corr-1",
                "race-corr-1",
                Instant.parse("2025-01-01T02:05:00Z"),
                Map.of(1, new BigDecimal("10.00")),
                "rules-v1",
                "WHOLE_DOLLAR_DOWN",
                "HKD",
                BigDecimal.ZERO,
                false,
                1,
                1,
                0
        ));

        assertThat(walletGateway.payoutRequests).hasSize(1);
        assertThat(walletGateway.payoutRequests.getFirst().correlationId()).isEqualTo("online-sale-req-corr-1");
        assertThat(eventGateway.betSettledEvents).hasSize(1);
        assertThat(eventGateway.betSettledEvents.getFirst().correlationId()).isEqualTo("online-sale-req-corr-1");
    }

    @Test
    void legSettledUsesRegisteredCorrelationAsWorkflowId() {
        BetRegisteredData registered = new BetRegisteredData(
                "bet-roll-42",
                "ticket-roll-42",
                "pool-roll-42",
                "acct-roll-42",
                new BigDecimal("10.00"),
                1,
                "WIN:1",
                new BigDecimal("100.00"),
                new BigDecimal("90.00"),
                "HKD",
                Instant.parse("2025-01-01T02:00:00Z")
        );
        String rollWorkflowId = "f0bec9f4-1f6c-4d48-8a95-dbecf0108fc6";
        service.recordRegisteredBet(registered, rollWorkflowId);

        service.settle(new DividendDeclaredData(
                "pool-roll-42",
                "race-roll-42",
                Instant.parse("2025-01-01T02:05:00Z"),
                Map.of(1, new BigDecimal("9.00")),
                "rules-v1",
                "WHOLE_DOLLAR_DOWN",
                "HKD",
                BigDecimal.ZERO,
                false,
                1,
                1,
                0
        ));

        assertThat(eventGateway.legSettledEvents).hasSize(1);
        EventEnvelope<LegSettledData> legSettledEnvelope = eventGateway.legSettledEvents.getFirst();
        assertThat(legSettledEnvelope.correlationId()).isEqualTo(rollWorkflowId);
        assertThat(legSettledEnvelope.payload().workflowId()).isEqualTo(rollWorkflowId);
        assertThat(legSettledEnvelope.payload().betId()).isEqualTo("bet-roll-42");
        assertThat(legSettledEnvelope.payload().finalLeg()).isFalse();
    }

    @Test
    void rollLegWinCarriesForwardUntilFinalLegAndOnlyPaysOutAtFinalLeg() {
        String workflowId = "f0bec9f4-1f6c-4d48-8a95-dbecf0108fc6";
        BetPlacedData legOne = new BetPlacedData(
                "ticket-roll-1",
                "bet-roll-1",
                "acct-roll-1",
                "pool-roll-1",
                new BetSelection(
                        BetPoolType.ROLL_WIN,
                        SelectionFormat.SIMPLE,
                        List.of(1L),
                        1,
                        Map.of("legNumber", "1", "totalLegs", "2")
                ),
                new BigDecimal("10.00"),
                "HKD",
                "ONLINE",
                "ACCEPTED",
                Instant.parse("2025-01-01T00:00:00Z")
        );
        service.recordBet(legOne, workflowId);

        service.settle(new DividendDeclaredData(
                "pool-roll-1",
                "race-roll",
                Instant.parse("2025-01-01T00:05:00Z"),
                Map.of(1, new BigDecimal("12.00")),
                "rules-v1",
                "WHOLE_DOLLAR_DOWN",
                "HKD",
                BigDecimal.ZERO,
                false,
                1,
                1,
                0
        ));

        assertThat(walletGateway.payoutRequests).isEmpty();
        EventEnvelope<LegSettledData> firstLeg = eventGateway.legSettledEvents.getFirst();
        assertThat(firstLeg.payload().legNumber()).isEqualTo(1);
        assertThat(firstLeg.payload().finalLeg()).isFalse();
        assertThat(firstLeg.payload().carryForwardAmount()).isEqualByComparingTo("120.00");
        assertThat(firstLeg.payload().payoutAmount()).isEqualByComparingTo("0.00");
        assertThat(firstLeg.payload().refundAmount()).isEqualByComparingTo("0.00");

        BetPlacedData legTwo = new BetPlacedData(
                "ticket-roll-2",
                "bet-roll-2",
                "acct-roll-1",
                "pool-roll-2",
                new BetSelection(
                        BetPoolType.ROLL_WIN,
                        SelectionFormat.SIMPLE,
                        List.of(1L),
                        1,
                        Map.of("legNumber", "2", "totalLegs", "2")
                ),
                new BigDecimal("120.00"),
                "HKD",
                "ONLINE",
                "ACCEPTED",
                Instant.parse("2025-01-01T00:10:00Z")
        );
        service.recordBet(legTwo, workflowId);

        service.settle(new DividendDeclaredData(
                "pool-roll-2",
                "race-roll",
                Instant.parse("2025-01-01T00:15:00Z"),
                Map.of(1, new BigDecimal("2.00")),
                "rules-v1",
                "WHOLE_DOLLAR_DOWN",
                "HKD",
                BigDecimal.ZERO,
                false,
                1,
                1,
                0
        ));

        assertThat(walletGateway.payoutRequests).hasSize(1);
        EventEnvelope<LegSettledData> secondLeg = eventGateway.legSettledEvents.get(1);
        assertThat(secondLeg.payload().legNumber()).isEqualTo(2);
        assertThat(secondLeg.payload().finalLeg()).isTrue();
        assertThat(secondLeg.payload().carryForwardAmount()).isEqualByComparingTo("0.00");
        assertThat(secondLeg.payload().payoutAmount()).isEqualByComparingTo("240.00");
    }

    @Test
    void rollBetWithoutLegNumberMetadataIsRejected() {
        BetPlacedData rollBetMissingLeg = new BetPlacedData(
                "ticket-roll-missing-leg",
                "bet-roll-missing-leg",
                "acct-roll",
                "pool-roll-missing-leg",
                new BetSelection(
                        BetPoolType.ROLL_WIN,
                        SelectionFormat.SIMPLE,
                        List.of(1L),
                        1,
                        Map.of("totalLegs", "2")
                ),
                new BigDecimal("10.00"),
                "HKD",
                "ONLINE",
                "ACCEPTED",
                Instant.parse("2025-01-01T00:00:00Z")
        );

        assertThatThrownBy(() -> service.recordBet(rollBetMissingLeg, "wf-missing-leg"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("requires both legNumber and totalLegs metadata");
    }

    @Test
    void rollBetWithoutTotalLegsMetadataIsRejected() {
        BetPlacedData rollBetMissingTotal = new BetPlacedData(
                "ticket-roll-missing-total",
                "bet-roll-missing-total",
                "acct-roll",
                "pool-roll-missing-total",
                new BetSelection(
                        BetPoolType.ROLL_WIN,
                        SelectionFormat.SIMPLE,
                        List.of(1L),
                        1,
                        Map.of("legNumber", "1")
                ),
                new BigDecimal("10.00"),
                "HKD",
                "ONLINE",
                "ACCEPTED",
                Instant.parse("2025-01-01T00:00:00Z")
        );

        assertThatThrownBy(() -> service.recordBet(rollBetMissingTotal, "wf-missing-total"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("requires both legNumber and totalLegs metadata");
    }

    @Test
    void issuesRefundInstructionWhenOutcomeRefunded() {
        BetPlacedData betPlaced = new BetPlacedData(
                "ticket-9",
                "bet-9",
                "acct-9",
                "pool-9",
                new BetSelection(BetPoolType.WIN, SelectionFormat.SIMPLE, List.of(1L), null, Map.of()),
                new BigDecimal("8.75"),
                "HKD",
                "ONLINE",
                "ACCEPTED",
                Instant.parse("2025-01-01T01:00:00Z")
        );
        service.recordBet(betPlaced);

        // Dividend map uses zero to signal refund.
        DividendDeclaredData dividend = new DividendDeclaredData(
                "pool-9",
                "race-9",
                Instant.parse("2025-01-01T01:05:00Z"),
                Map.of(SelectionIndexResolver.resolve(betPlaced.selection()).orElse(-1), BigDecimal.ZERO),
                List.of(new DividendDeclaredData.SelectionDividend("WIN:1", BigDecimal.ZERO)),
                "rules-v1",
                "WHOLE_DOLLAR_DOWN",
                "HKD",
                BigDecimal.ZERO,
                false,
                1,
                1,
                0
        );

        service.settle(dividend);

        assertThat(walletGateway.refundRequests).hasSize(1);
        assertThat(walletGateway.payoutRequests).isEmpty();
    }

    @Test
    void duplicateDividendDeclarationBecomesNoopAfterFirstSettlement() {
        BetRegisteredData registered = new BetRegisteredData(
                "bet-dup-1",
                "ticket-dup-1",
                "pool-dup-1",
                "acct-dup-1",
                new BigDecimal("10.00"),
                1,
                "WIN:1",
                new BigDecimal("100.00"),
                new BigDecimal("50.00"),
                "HKD",
                Instant.parse("2025-01-01T02:00:00Z")
        );
        service.recordRegisteredBet(registered);

        DividendDeclaredData dividend = new DividendDeclaredData(
                "pool-dup-1",
                "race-dup-1",
                Instant.parse("2025-01-01T02:05:00Z"),
                Map.of(1, new BigDecimal("7.00")),
                "rules-v1",
                "WHOLE_DOLLAR_DOWN",
                "HKD",
                BigDecimal.ZERO,
                false,
                1,
                1,
                0
        );

        service.settle(dividend);
        service.settle(dividend);

        assertThat(eventGateway.betSettledEvents).hasSize(1);
        assertThat(eventGateway.settlementCompletedEvents).hasSize(1);
        assertThat(walletGateway.payoutRequests).hasSize(1);
    }

    @Test
    void emitsPositiveAdjustmentForWalletBet() {
        BetRegisteredData registered = new BetRegisteredData(
                "bet-rect-pos",
                "ticket-rect-pos",
                "pool-rect",
                "acct-rect",
                new BigDecimal("10.00"),
                1,
                "WIN:1",
                new BigDecimal("100.00"),
                new BigDecimal("50.00"),
                "HKD",
                Instant.parse("2025-01-01T02:00:00Z")
        );
        service.recordRegisteredBet(registered);
        service.settle(new DividendDeclaredData(
                "pool-rect", "race-rect", Instant.parse("2025-01-01T02:05:00Z"),
                Map.of(1, new BigDecimal("8.00")),
                "rules-v1", "WHOLE_DOLLAR_DOWN", "HKD", BigDecimal.ZERO, false,
                1, 1, 0
        ));

        service.settle(new DividendDeclaredData(
                "pool-rect", "race-rect", Instant.parse("2025-01-01T02:10:00Z"),
                Map.of(1, new BigDecimal("9.00")),
                "rules-v1", "WHOLE_DOLLAR_DOWN", "HKD", BigDecimal.ZERO, false,
                2, 2, 1
        ));

        assertThat(eventGateway.betAdjustmentComputedEvents).hasSize(1);
        BetAdjustmentComputedData adjustment = eventGateway.betAdjustmentComputedEvents.getFirst().payload();
        assertThat(adjustment.delta()).isEqualByComparingTo("10.00");
        assertThat(adjustment.fromDividendVersion()).isEqualTo(1);
        assertThat(adjustment.toDividendVersion()).isEqualTo(2);
        assertThat(adjustment.payoutChannel()).isEqualTo("WALLET_ACCOUNT");
        assertThat(adjustment.bettorFinality()).isEqualTo("RECTIFIABLE");
    }

    @Test
    void emitsNegativeAdjustmentForWalletBet() {
        BetRegisteredData registered = new BetRegisteredData(
                "bet-rect-neg", "ticket-rect-neg", "pool-rect-neg", "acct-rect-neg",
                new BigDecimal("10.00"), 1, "WIN:1", new BigDecimal("100.00"), new BigDecimal("50.00"), "HKD",
                Instant.parse("2025-01-01T02:00:00Z")
        );
        service.recordRegisteredBet(registered);
        service.settle(new DividendDeclaredData(
                "pool-rect-neg", "race-rect-neg", Instant.parse("2025-01-01T02:05:00Z"),
                Map.of(1, new BigDecimal("9.00")),
                "rules-v1", "WHOLE_DOLLAR_DOWN", "HKD", BigDecimal.ZERO, false,
                1, 1, 0
        ));
        service.settle(new DividendDeclaredData(
                "pool-rect-neg", "race-rect-neg", Instant.parse("2025-01-01T02:10:00Z"),
                Map.of(1, new BigDecimal("8.00")),
                "rules-v1", "WHOLE_DOLLAR_DOWN", "HKD", BigDecimal.ZERO, false,
                2, 2, 1
        ));

        assertThat(eventGateway.betAdjustmentComputedEvents).hasSize(1);
        assertThat(eventGateway.betAdjustmentComputedEvents.getFirst().payload().delta()).isEqualByComparingTo("-10.00");
    }

    @Test
    void zeroDeltaRectificationIsNoop() {
        BetRegisteredData registered = new BetRegisteredData(
                "bet-rect-zero", "ticket-rect-zero", "pool-rect-zero", "acct-rect-zero",
                new BigDecimal("10.00"), 1, "WIN:1", new BigDecimal("100.00"), new BigDecimal("50.00"), "HKD",
                Instant.parse("2025-01-01T02:00:00Z")
        );
        service.recordRegisteredBet(registered);
        service.settle(new DividendDeclaredData(
                "pool-rect-zero", "race-rect-zero", Instant.parse("2025-01-01T02:05:00Z"),
                Map.of(1, new BigDecimal("8.00")),
                "rules-v1", "WHOLE_DOLLAR_DOWN", "HKD", BigDecimal.ZERO, false,
                1, 1, 0
        ));
        service.settle(new DividendDeclaredData(
                "pool-rect-zero", "race-rect-zero", Instant.parse("2025-01-01T02:10:00Z"),
                Map.of(1, new BigDecimal("8.00")),
                "rules-v1", "WHOLE_DOLLAR_DOWN", "HKD", BigDecimal.ZERO, false,
                2, 2, 1
        ));

        assertThat(eventGateway.betAdjustmentComputedEvents).isEmpty();
    }

    @Test
    void retailCashFinalPathDoesNotEmitAdjustment() {
        repository.saveBet(new SettlementBet(
                "bet-retail",
                "ticket-retail",
                null,
                null,
                "pool-retail",
                1,
                new BigDecimal("10.00"),
                "HKD",
                "RETAIL_CASH",
                "BETTOR_FINAL",
                false,
                null,
                null
        ));
        service.settle(new DividendDeclaredData(
                "pool-retail", "race-retail", Instant.parse("2025-01-01T02:05:00Z"),
                Map.of(1, new BigDecimal("9.00")),
                "rules-v1", "WHOLE_DOLLAR_DOWN", "HKD", BigDecimal.ZERO, false,
                1, 1, 0
        ));
        service.settle(new DividendDeclaredData(
                "pool-retail", "race-retail", Instant.parse("2025-01-01T02:10:00Z"),
                Map.of(1, new BigDecimal("8.00")),
                "rules-v1", "WHOLE_DOLLAR_DOWN", "HKD", BigDecimal.ZERO, false,
                2, 2, 1
        ));

        assertThat(eventGateway.betAdjustmentComputedEvents).isEmpty();
    }

    @Test
    void explicitBettorFinalityOverridesAccountProxy() {
        repository.saveBet(new SettlementBet(
                "bet-retail-acct",
                "ticket-retail-acct",
                "acct-retail-acct",
                null,
                "pool-retail-acct",
                1,
                new BigDecimal("10.00"),
                "HKD",
                "RETAIL_CASH",
                "BETTOR_FINAL",
                false,
                null,
                null
        ));
        service.settle(new DividendDeclaredData(
                "pool-retail-acct", "race-retail-acct", Instant.parse("2025-01-01T02:05:00Z"),
                Map.of(1, new BigDecimal("9.00")),
                "rules-v1", "WHOLE_DOLLAR_DOWN", "HKD", BigDecimal.ZERO, false,
                1, 1, 0
        ));
        service.settle(new DividendDeclaredData(
                "pool-retail-acct", "race-retail-acct", Instant.parse("2025-01-01T02:10:00Z"),
                Map.of(1, new BigDecimal("8.00")),
                "rules-v1", "WHOLE_DOLLAR_DOWN", "HKD", BigDecimal.ZERO, false,
                2, 2, 1
        ));

        assertThat(eventGateway.betAdjustmentComputedEvents).isEmpty();
    }

    @Test
    void duplicateCorrectedDividendReplayIsIgnored() {
        BetRegisteredData registered = new BetRegisteredData(
                "bet-rect-dup", "ticket-rect-dup", "pool-rect-dup", "acct-rect-dup",
                new BigDecimal("10.00"), 1, "WIN:1", new BigDecimal("100.00"), new BigDecimal("50.00"), "HKD",
                Instant.parse("2025-01-01T02:00:00Z")
        );
        service.recordRegisteredBet(registered);
        service.settle(new DividendDeclaredData(
                "pool-rect-dup", "race-rect-dup", Instant.parse("2025-01-01T02:05:00Z"),
                Map.of(1, new BigDecimal("9.00")),
                "rules-v1", "WHOLE_DOLLAR_DOWN", "HKD", BigDecimal.ZERO, false,
                1, 1, 0
        ));
        DividendDeclaredData corrected = new DividendDeclaredData(
                "pool-rect-dup", "race-rect-dup", Instant.parse("2025-01-01T02:10:00Z"),
                Map.of(1, new BigDecimal("8.00")),
                "rules-v1", "WHOLE_DOLLAR_DOWN", "HKD", BigDecimal.ZERO, false,
                2, 2, 1
        );
        service.settle(corrected);
        service.settle(corrected);

        assertThat(eventGateway.betAdjustmentComputedEvents).hasSize(1);
    }

    @Test
    void adjustmentEventIdentityIsDeterministic() {
        BetRegisteredData registered = new BetRegisteredData(
                "bet-rect-id", "ticket-rect-id", "pool-rect-id", "acct-rect-id",
                new BigDecimal("10.00"), 1, "WIN:1", new BigDecimal("100.00"), new BigDecimal("50.00"), "HKD",
                Instant.parse("2025-01-01T02:00:00Z")
        );
        service.recordRegisteredBet(registered);
        service.settle(new DividendDeclaredData(
                "pool-rect-id", "race-rect-id", Instant.parse("2025-01-01T02:05:00Z"),
                Map.of(1, new BigDecimal("9.00")),
                "rules-v1", "WHOLE_DOLLAR_DOWN", "HKD", BigDecimal.ZERO, false,
                1, 1, 0
        ));
        service.settle(new DividendDeclaredData(
                "pool-rect-id", "race-rect-id", Instant.parse("2025-01-01T02:10:00Z"),
                Map.of(1, new BigDecimal("8.00")),
                "rules-v1", "WHOLE_DOLLAR_DOWN", "HKD", BigDecimal.ZERO, false,
                2, 2, 1
        ));

        EventEnvelope<BetAdjustmentComputedData> envelope = eventGateway.betAdjustmentComputedEvents.getFirst();
        assertThat(envelope.eventId()).isEqualTo("baf77d13-e253-3746-bbe7-439d419cc8dd");
    }

    private static final class InMemorySettlementRepository implements SettlementRepository {

        private final List<SettlementBet> savedBets = new ArrayList<>();
        private final List<BetSettlementOutcome> recordedOutcomes = new ArrayList<>();
        private final Map<String, List<SettledBetBasis>> settledByPoolAndVersion = new HashMap<>();
        private SettlementCompletedData lastSummary;

        @Override
        public void saveBet(SettlementBet bet) {
            savedBets.add(bet);
        }

        @Override
        public List<SettlementBet> findBetsByPoolId(String poolId) {
            return savedBets.stream()
                    .filter(bet -> bet.poolId().equals(poolId))
                    .toList();
        }

        @Override
        public List<SettledBetBasis> findSettledBetsByPoolIdAndDividendVersion(String poolId, int dividendVersion) {
            return settledByPoolAndVersion.getOrDefault(key(poolId, dividendVersion), List.of());
        }

        @Override
        public boolean hasSettledBetsForPoolAndDividendVersion(String poolId, int dividendVersion) {
            return settledByPoolAndVersion.containsKey(key(poolId, dividendVersion));
        }

        @Override
        public void recordSettlement(String settlementId,
                                     String poolId,
                                     String raceId,
                                     List<SettlementBet> bets,
                                     List<BetSettlementOutcome> outcomes,
                                     java.math.BigDecimal totalPayout,
                                     String currency,
                                     Instant settledAt,
                                     int resultVersion,
                                     int dividendVersion,
                                     int previousDividendVersion) {
            recordedOutcomes.addAll(outcomes);
            savedBets.removeIf(bet -> bet.poolId().equals(poolId));
            Map<String, SettlementBet> betIndex = bets.stream()
                    .collect(java.util.stream.Collectors.toMap(SettlementBet::betId, bet -> bet));
            List<SettledBetBasis> basis = outcomes.stream()
                    .map(outcome -> {
                        SettlementBet bet = betIndex.get(outcome.betId());
                        return new SettledBetBasis(
                                outcome.betId(),
                                bet != null ? bet.ticketId() : null,
                                bet != null ? bet.accountId() : null,
                                bet != null ? bet.payoutChannel() : null,
                                bet != null ? bet.bettorFinality() : null,
                                poolId,
                                raceId,
                                bet != null ? bet.selectionIndex() : -1,
                                bet != null ? bet.selectionKey() : null,
                                bet != null && bet.selectionRef() != null ? bet.selectionRef().selectionMask1() : 0L,
                                bet != null && bet.selectionRef() != null ? bet.selectionRef().selectionMask2() : 0L,
                                bet != null && bet.selectionRef() != null ? bet.selectionRef().selectionMask3() : 0L,
                                bet != null && bet.selectionRef() != null ? bet.selectionRef().selectionMask4() : 0L,
                                bet != null ? bet.stake() : BigDecimal.ZERO,
                                outcome.payout(),
                                outcome.refund(),
                                currency,
                                resultVersion,
                                dividendVersion,
                                previousDividendVersion
                        );
                    })
                    .toList();
            settledByPoolAndVersion.put(key(poolId, dividendVersion), basis);
            lastSummary = new SettlementCompletedData(
                    settlementId,
                    poolId,
                    totalPayout,
                    (long) outcomes.size(),
                    "COMPLETED",
                    settledAt,
                    currency
            );
        }

        private String key(String poolId, int version) {
            return poolId + "#" + version;
        }
    }

    private static final class RecordingSettlementEventGateway implements SettlementEventGateway {

        private final List<EventEnvelope<BetSettledData>> betSettledEvents = new ArrayList<>();
        private final List<EventEnvelope<LegSettledData>> legSettledEvents = new ArrayList<>();
        private final List<EventEnvelope<BetAdjustmentComputedData>> betAdjustmentComputedEvents = new ArrayList<>();
        private final List<EventEnvelope<SettlementCompletedData>> settlementCompletedEvents = new ArrayList<>();

        @Override
        public void publishBetSettled(EventEnvelope<BetSettledData> envelope) {
            betSettledEvents.add(envelope);
        }

        @Override
        public void publishLegSettled(EventEnvelope<LegSettledData> envelope) {
            legSettledEvents.add(envelope);
        }

        @Override
        public void publishSettlementCompleted(EventEnvelope<SettlementCompletedData> envelope) {
            settlementCompletedEvents.add(envelope);
        }

        @Override
        public void publishBetAdjustmentComputed(EventEnvelope<BetAdjustmentComputedData> envelope) {
            betAdjustmentComputedEvents.add(envelope);
        }
    }

    private static final class RecordingWalletSettlementGateway implements WalletSettlementGateway {

        private final List<EventEnvelope<BetSettledData>> payoutRequests = new ArrayList<>();
        private final List<EventEnvelope<BetSettledData>> refundRequests = new ArrayList<>();

        @Override
        public void requestPayout(EventEnvelope<BetSettledData> betSettled) {
            payoutRequests.add(betSettled);
        }

        @Override
        public void requestRefund(EventEnvelope<BetSettledData> betSettled) {
            refundRequests.add(betSettled);
        }
    }
}
