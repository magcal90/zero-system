package com.zero.settlement.domain.application.service;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetSettledData;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.common.domain.events.settlement.SettlementCompletedData;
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
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SettlementProcessingServiceTest {

    private InMemorySettlementRepository repository;
    private RecordingSettlementEventGateway eventGateway;
    private SettlementProcessingService service;

    @BeforeEach
    void setUp() {
        repository = new InMemorySettlementRepository();
        eventGateway = new RecordingSettlementEventGateway();
        service = new SettlementProcessingService(
                repository,
                eventGateway,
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
                Map.of(1, new BigDecimal("12.30")),
                "rules-v1",
                "NEAREST_TENTH",
                "HKD"
        );

        service.settle(dividend);

        assertThat(repository.savedBets).isEmpty();
        assertThat(repository.recordedOutcomes).hasSize(1);
        assertThat(eventGateway.betSettledEvents).hasSize(1);
        assertThat(eventGateway.settlementCompletedEvents).hasSize(1);
        BetSettledData payload = eventGateway.betSettledEvents.get(0).payload();
        assertThat(payload.payoutAmount()).isEqualByComparingTo("123.00");
    }

    private static final class InMemorySettlementRepository implements SettlementRepository {

        private final List<SettlementBet> savedBets = new ArrayList<>();
        private final List<BetSettlementOutcome> recordedOutcomes = new ArrayList<>();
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
        public void recordSettlement(String settlementId,
                                     String poolId,
                                     List<SettlementBet> bets,
                                     List<BetSettlementOutcome> outcomes,
                                     java.math.BigDecimal totalPayout,
                                     String currency,
                                     Instant settledAt) {
            recordedOutcomes.addAll(outcomes);
            savedBets.removeIf(bet -> bet.poolId().equals(poolId));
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
    }

    private static final class RecordingSettlementEventGateway implements SettlementEventGateway {

        private final List<EventEnvelope<BetSettledData>> betSettledEvents = new ArrayList<>();
        private final List<EventEnvelope<SettlementCompletedData>> settlementCompletedEvents = new ArrayList<>();

        @Override
        public void publishBetSettled(EventEnvelope<BetSettledData> envelope) {
            betSettledEvents.add(envelope);
        }

        @Override
        public void publishSettlementCompleted(EventEnvelope<SettlementCompletedData> envelope) {
            settlementCompletedEvents.add(envelope);
        }
    }
}
