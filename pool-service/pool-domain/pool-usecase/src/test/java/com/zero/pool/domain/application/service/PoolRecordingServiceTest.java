package com.zero.pool.domain.application.service;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.CanonicalSelectionRef;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.pool.PoolUpdatedData;
import com.zero.pool.domain.core.PoolLedger;
import com.zero.pool.domain.core.PoolSnapshot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PoolRecordingServiceTest {

    private RecordingPoolRepository repository;
    private RecordingPoolEventGateway eventGateway;
    private PoolRecordingService service;

    @BeforeEach
    void setUp() {
        repository = new RecordingPoolRepository();
        eventGateway = new RecordingPoolEventGateway();
        service = new PoolRecordingService(repository, eventGateway);
    }

    @Test
    void recordsBetAndEmitsSnapshot() {
        BetSelection selection = new BetSelection(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(1L),
                1,
                Map.of("runner", "1")
        );
        BetPlacedData betPlaced = new BetPlacedData(
                "ticket-1",
                "bet-1",
                "acct-1",
                "pool-1",
                selection,
                BigDecimal.TEN,
                "HKD",
                "ONLINE",
                "ACCEPTED",
                Instant.parse("2025-01-01T00:00:00Z")
        );

        PoolRecordingService.PoolRecordResult result = service.record(betPlaced);
        PoolSnapshot snapshot = result.snapshot();

        assertThat(snapshot.totalStake()).isEqualByComparingTo(BigDecimal.TEN);
        assertThat(repository.savedLedger).isNotNull();
        assertThat(eventGateway.lastEnvelope).isNotNull();
        assertThat(eventGateway.lastEnvelope.payload().poolId()).isEqualTo("pool-1");
        assertThat(eventGateway.lastEnvelope.payload().selectionTotals()).containsEntry("WIN:1", new BigDecimal("10.000000"));
        assertThat(result.selectionIndex()).isEqualTo(-1);
        assertThat(result.selectionTotal()).isEqualByComparingTo(BigDecimal.TEN);
    }

    @Test
    void expandsMultiRunnerWinSelectionBeforeRecordingInvestmentTotals() {
        BetSelection selection = new BetSelection(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(0b111L),
                3,
                Map.of()
        );
        BetPlacedData betPlaced = new BetPlacedData(
                "ticket-1",
                "bet-1",
                "acct-1",
                "pool-1",
                selection,
                new BigDecimal("30.00"),
                "HKD",
                "ONLINE",
                "ACCEPTED",
                Instant.parse("2025-01-01T00:00:00Z")
        );

        PoolSnapshot snapshot = service.record(betPlaced).snapshot();

        assertThat(snapshot.totalStake()).isEqualByComparingTo("30.00");
        assertThat(snapshot.selectionTotals())
                .containsEntry("WIN:1", new BigDecimal("10.000000"))
                .containsEntry("WIN:2", new BigDecimal("10.000000"))
                .containsEntry("WIN:3", new BigDecimal("10.000000"));
        assertThat(snapshot.selectionRefTotals())
                .containsEntry(new CanonicalSelectionRef(1L, 0L, 0L, 0L, false), new BigDecimal("10.000000"))
                .containsEntry(new CanonicalSelectionRef(2L, 0L, 0L, 0L, false), new BigDecimal("10.000000"))
                .containsEntry(new CanonicalSelectionRef(4L, 0L, 0L, 0L, false), new BigDecimal("10.000000"));
        assertThat(eventGateway.lastEnvelope.payload().selectionTotals())
                .containsEntry("WIN:1", new BigDecimal("10.000000"))
                .containsEntry("WIN:2", new BigDecimal("10.000000"))
                .containsEntry("WIN:3", new BigDecimal("10.000000"));
    }

    @Test
    void expandsForecastAsUnorderedPairsBeforeRecordingInvestmentTotals() {
        BetSelection selection = new BetSelection(
                BetPoolType.FORECAST,
                SelectionFormat.BOX,
                List.of(0b111L, 0b111L),
                3,
                Map.of()
        );
        BetPlacedData betPlaced = new BetPlacedData(
                "ticket-1",
                "bet-1",
                "acct-1",
                "pool-1",
                selection,
                new BigDecimal("30.00"),
                "HKD",
                "ONLINE",
                "ACCEPTED",
                Instant.parse("2025-01-01T00:00:00Z")
        );

        PoolSnapshot snapshot = service.record(betPlaced).snapshot();

        assertThat(snapshot.totalStake()).isEqualByComparingTo("30.00");
        assertThat(snapshot.selectionTotals())
                .containsEntry("FORECAST:1,2", new BigDecimal("10.000000"))
                .containsEntry("FORECAST:1,3", new BigDecimal("10.000000"))
                .containsEntry("FORECAST:2,3", new BigDecimal("10.000000"));
        assertThat(snapshot.selectionRefTotals())
                .containsEntry(new CanonicalSelectionRef(3L, 0L, 0L, 0L, false), new BigDecimal("10.000000"))
                .containsEntry(new CanonicalSelectionRef(5L, 0L, 0L, 0L, false), new BigDecimal("10.000000"))
                .containsEntry(new CanonicalSelectionRef(6L, 0L, 0L, 0L, false), new BigDecimal("10.000000"));
        assertThat(eventGateway.lastEnvelope.payload().selectionTotals())
                .containsEntry("FORECAST:1,2", new BigDecimal("10.000000"))
                .containsEntry("FORECAST:1,3", new BigDecimal("10.000000"))
                .containsEntry("FORECAST:2,3", new BigDecimal("10.000000"));
    }

    private static final class RecordingPoolRepository implements PoolRepository {

        private PoolLedger savedLedger;

        @Override
        public Optional<PoolLedger> findByPoolId(String poolId) {
            return Optional.ofNullable(savedLedger);
        }

        @Override
        public void save(PoolLedger ledger) {
            this.savedLedger = ledger;
        }
    }

    private static final class RecordingPoolEventGateway implements PoolEventGateway {

        private EventEnvelope<PoolUpdatedData> lastEnvelope;

        @Override
        public void publishPoolUpdated(EventEnvelope<PoolUpdatedData> envelope) {
            this.lastEnvelope = envelope;
        }

        @Override
        public void publishPoolSnapshot(EventEnvelope<com.zero.common.domain.events.pool.PoolSnapshotData> envelope) {
            // not exercised in this test
        }

        @Override
        public void publishBetRegistered(EventEnvelope<com.zero.common.domain.events.bets.BetRegisteredData> envelope) {
            // not exercised in this test
        }

        @Override
        public void publishBetRejected(EventEnvelope<com.zero.common.domain.events.bets.BetRejectedData> envelope) {
            // not exercised in this test
        }

        @Override
        public void publishPoolRegisterAccepted(EventEnvelope<com.zero.common.domain.events.pool.PoolRegisterAcceptedData> envelope) {
        }

        @Override
        public void publishPoolRegisterRejected(EventEnvelope<com.zero.common.domain.events.pool.PoolRegisterRejectedData> envelope) {
        }

        @Override
        public void publishPoolTotalsUpdated(EventEnvelope<com.zero.common.domain.events.pool.PoolTotalsUpdatedData> envelope) {
        }
    }
}
