package com.zero.pool.domain.application.service;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.pool.PoolUpdatedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.pool.domain.core.PoolDefinition;
import com.zero.pool.domain.core.PoolLedger;
import com.zero.pool.domain.core.PoolStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class PoolRegistrationCoordinatorTest {

    private RecordingPoolRepository poolRepository;
    private InMemoryPoolDefinitionRepository definitionRepository;
    private RecordingPoolEventGateway eventGateway;
    private InMemoryPendingRepository pendingRepository;
    private InMemoryProjectionWriter projectionWriter;
    private PoolRecordingService recordingService;
    private PoolRegistrationCoordinator coordinator;

    @BeforeEach
    void setUp() {
        poolRepository = new RecordingPoolRepository();
        definitionRepository = new InMemoryPoolDefinitionRepository();
        eventGateway = new RecordingPoolEventGateway();
        pendingRepository = new InMemoryPendingRepository();
        projectionWriter = new InMemoryProjectionWriter();
        recordingService = new PoolRecordingService(poolRepository, eventGateway);
        coordinator = new PoolRegistrationCoordinator(recordingService, eventGateway, definitionRepository, pendingRepository, projectionWriter);

        PoolDefinition definition = PoolDefinition.create("pool-1", "race-1", BetPoolType.WIN, new BigDecimal("0.18"), new BigDecimal("1.00"), "HKD");
        definition.activate();
        definitionRepository.save(definition);
        poolRepository.save(PoolLedger.create("pool-1", "WIN"));
    }

    @Test
    void completesRegistrationAndPublishesEvents() {
        BetSelection selection = new BetSelection(BetPoolType.WIN, SelectionFormat.SIMPLE, java.util.List.of(1L));
        BetPlacedData betPlaced = new BetPlacedData(
                "bet-1",
                "bet-1",
                "acct-1",
                "pool-1",
                selection,
                new BigDecimal("10.00"),
                "HKD",
                "ONLINE",
                "ACCEPTED",
                Instant.parse("2025-01-01T00:00:00Z")
        );
        pendingRepository.save(betPlaced);

        WalletDebitedData walletDebited = new WalletDebitedData("wallet-1", "acct-1", "txn-1", new BigDecimal("10.00"), new BigDecimal("90.00"), "HKD", "bet-1", Instant.parse("2025-01-01T00:00:01Z"));

        coordinator.completeRegistration(betPlaced, walletDebited);

        assertThat(eventGateway.lastBetRegistered).isNotNull();
        assertThat(eventGateway.lastBetRegistered.correlationId()).isEqualTo("bet-1");
        BetRegisteredData payload = eventGateway.lastBetRegistered.payload();
        assertThat(payload.betId()).isEqualTo("bet-1");
        assertThat(payload.selectionKey()).isEqualTo("WIN:1");
        assertThat(payload.selectionMask1()).isEqualTo(1L);
        assertThat(payload.selectionTotal()).isEqualByComparingTo("10.00");
        assertThat(eventGateway.lastRegisterAccepted).isNotNull();
        assertThat(eventGateway.lastRegisterAccepted.payload().selectionKey()).isEqualTo("WIN:1");
        assertThat(eventGateway.lastRegisterAccepted.payload().selectionMask1()).isEqualTo(1L);
        assertThat(eventGateway.lastTotalsUpdated).isNotNull();
        assertThat(projectionWriter.lastView).isNotNull();
        assertThat(projectionWriter.lastView.raceId()).isEqualTo("race-1");
        assertThat(projectionWriter.lastView.estimatedDividends()).containsKey(1);
        assertThat(pendingRepository.findByBetId("bet-1"))
                .map(BetPlacedData::status)
                .contains("REGISTERED");
    }

    @Test
    void publishesRejectionWhenPoolInactive() {
        definitionRepository.findByPoolId("pool-1").ifPresent(PoolDefinition::lock);

        BetPlacedData betPlaced = minimalBetPlaced("bet-inactive");
        pendingRepository.save(betPlaced);
        WalletDebitedData walletDebited = walletDebited("bet-inactive", new BigDecimal("5.00"));

        coordinator.completeRegistration(betPlaced, walletDebited);

        assertThat(eventGateway.lastBetRejected).isNotNull();
        assertThat(eventGateway.lastBetRejected.payload().reason()).isEqualTo(com.zero.common.domain.events.bets.BetRejectedReason.POOL_CLOSED);
        assertThat(eventGateway.lastRegisterRejected).isNotNull();
        assertThat(pendingRepository.findByBetId("bet-inactive"))
                .map(BetPlacedData::status)
                .contains("REJECTED");
    }

    @Test
    void publishesRejectionWhenStakeMismatch() {
        BetPlacedData betPlaced = minimalBetPlaced("bet-mismatch");
        pendingRepository.save(betPlaced);
        WalletDebitedData walletDebited = walletDebited("bet-mismatch", new BigDecimal("100.00"));

        coordinator.completeRegistration(betPlaced, walletDebited);

        assertThat(eventGateway.lastBetRejected).isNotNull();
        assertThat(eventGateway.lastBetRejected.payload().reason()).isEqualTo(com.zero.common.domain.events.bets.BetRejectedReason.SYSTEM_ERROR);
        assertThat(eventGateway.lastRegisterRejected).isNotNull();
    }

    @Test
    void ignoresDuplicateRegistrationAfterAlreadyRegistered() {
        BetSelection selection = new BetSelection(BetPoolType.WIN, SelectionFormat.SIMPLE, java.util.List.of(1L));
        BetPlacedData betPlaced = new BetPlacedData(
                "bet-dup",
                "bet-dup",
                "acct-1",
                "pool-1",
                selection,
                new BigDecimal("10.00"),
                "HKD",
                "ONLINE",
                "PENDING",
                Instant.parse("2025-01-01T00:00:00Z")
        );
        pendingRepository.save(betPlaced);
        WalletDebitedData walletDebited = walletDebited("bet-dup", new BigDecimal("10.00"));

        coordinator.completeRegistration(betPlaced, walletDebited);
        BigDecimal afterFirst = poolRepository.findByPoolId("pool-1").orElseThrow().snapshot().totalStake();

        BetPlacedData duplicateInput = new BetPlacedData(
                "bet-dup",
                "bet-dup",
                "acct-1",
                "pool-1",
                selection,
                new BigDecimal("10.00"),
                "HKD",
                "ONLINE",
                "PENDING",
                Instant.parse("2025-01-01T00:00:01Z")
        );
        coordinator.completeRegistration(duplicateInput, walletDebited);
        BigDecimal afterSecond = poolRepository.findByPoolId("pool-1").orElseThrow().snapshot().totalStake();

        assertThat(afterSecond).isEqualByComparingTo(afterFirst);
        assertThat(eventGateway.betRegisteredCount).isEqualTo(1);
    }

    @Test
    void preservesExplicitCorrelationAcrossPoolEvents() {
        BetPlacedData betPlaced = minimalBetPlaced("bet-corr");
        pendingRepository.save(betPlaced);
        WalletDebitedData walletDebited = walletDebited("bet-corr", new BigDecimal("5.00"));

        coordinator.completeRegistration(betPlaced, walletDebited, "req-123");

        assertThat(eventGateway.lastBetRegistered.correlationId()).isEqualTo("req-123");
        assertThat(eventGateway.lastRegisterAccepted.correlationId()).isEqualTo("req-123");
        assertThat(eventGateway.lastTotalsUpdated.correlationId()).isEqualTo("req-123");
    }

    private static final class RecordingPoolRepository implements PoolRepository {

        private final Map<String, PoolLedger> store = new HashMap<>();

        @Override
        public Optional<PoolLedger> findByPoolId(String poolId) {
            return Optional.ofNullable(store.get(poolId));
        }

        @Override
        public void save(PoolLedger ledger) {
            store.put(ledger.snapshot().poolId(), ledger);
        }
    }

    private static final class InMemoryPoolDefinitionRepository implements PoolDefinitionRepository {

        private final Map<String, PoolDefinition> store = new HashMap<>();

        @Override
        public void save(PoolDefinition pool) {
            store.put(pool.poolId(), pool);
        }

        @Override
        public Optional<PoolDefinition> findByPoolId(String poolId) {
            return Optional.ofNullable(store.get(poolId));
        }

        @Override
        public java.util.List<PoolDefinition> findByRaceId(String raceId) {
            return store.values().stream()
                    .filter(definition -> definition.raceId().equals(raceId))
                    .toList();
        }
    }

    private static final class RecordingPoolEventGateway implements PoolEventGateway {

        private EventEnvelope<com.zero.common.domain.events.pool.PoolUpdatedData> lastEnvelope;
        private EventEnvelope<com.zero.common.domain.events.pool.PoolSnapshotData> lastSnapshot;
        private EventEnvelope<BetRegisteredData> lastBetRegistered;
        private EventEnvelope<com.zero.common.domain.events.bets.BetRejectedData> lastBetRejected;
        private EventEnvelope<com.zero.common.domain.events.pool.PoolRegisterAcceptedData> lastRegisterAccepted;
        private EventEnvelope<com.zero.common.domain.events.pool.PoolRegisterRejectedData> lastRegisterRejected;
        private EventEnvelope<com.zero.common.domain.events.pool.PoolTotalsUpdatedData> lastTotalsUpdated;
        private int betRegisteredCount;

        @Override
        public void publishPoolUpdated(EventEnvelope<PoolUpdatedData> envelope) {
            this.lastEnvelope = envelope;
        }

        @Override
        public void publishPoolSnapshot(EventEnvelope<com.zero.common.domain.events.pool.PoolSnapshotData> envelope) {
            this.lastSnapshot = envelope;
        }

        @Override
        public void publishBetRegistered(EventEnvelope<BetRegisteredData> envelope) {
            this.lastBetRegistered = envelope;
            this.betRegisteredCount++;
        }

        @Override
        public void publishBetRejected(EventEnvelope<com.zero.common.domain.events.bets.BetRejectedData> envelope) {
            this.lastBetRejected = envelope;
        }

        @Override
        public void publishPoolRegisterAccepted(EventEnvelope<com.zero.common.domain.events.pool.PoolRegisterAcceptedData> envelope) {
            this.lastRegisterAccepted = envelope;
        }

        @Override
        public void publishPoolRegisterRejected(EventEnvelope<com.zero.common.domain.events.pool.PoolRegisterRejectedData> envelope) {
            this.lastRegisterRejected = envelope;
        }

        @Override
        public void publishPoolTotalsUpdated(EventEnvelope<com.zero.common.domain.events.pool.PoolTotalsUpdatedData> envelope) {
            this.lastTotalsUpdated = envelope;
        }
    }

    private static final class InMemoryPendingRepository implements PendingBetRepository {

        private final Map<String, BetPlacedData> store = new HashMap<>();

        @Override
        public void save(BetPlacedData betPlacedData) {
            store.put(betPlacedData.betId(), betPlacedData);
        }

        @Override
        public Optional<BetPlacedData> findByBetId(String betId) {
            return Optional.ofNullable(store.get(betId));
        }

        @Override
        public Optional<BetPlacedData> findByTicketId(String ticketId) {
            return store.values().stream()
                    .filter(bet -> ticketId.equals(bet.ticketId()))
                    .findFirst();
        }

        @Override
        public void delete(String betId) {
            store.remove(betId);
        }
    }

    private static final class InMemoryProjectionWriter implements PoolOddsProjectionWriter {

        private PoolOddsView lastView;

        @Override
        public void write(PoolOddsView view) {
            lastView = view;
        }

        @Override
        public Optional<PoolOddsView> find(String poolId) {
            return Optional.ofNullable(lastView).filter(view -> view.poolId().equals(poolId));
        }
    }

    private BetPlacedData minimalBetPlaced(String betId) {
        BetSelection selection = new BetSelection(BetPoolType.WIN, SelectionFormat.SIMPLE, java.util.List.of(1L));
        return new BetPlacedData(
                betId,
                betId,
                "acct-1",
                "pool-1",
                selection,
                new BigDecimal("5.00"),
                "HKD",
                "ONLINE",
                "PENDING",
                Instant.parse("2025-01-01T00:00:00Z")
        );
    }

    private WalletDebitedData walletDebited(String betId, BigDecimal amount) {
        return new WalletDebitedData(
                "wallet-1",
                "acct-1",
                "txn-" + betId,
                amount,
                new BigDecimal("90.00"),
                "HKD",
                betId,
                Instant.parse("2025-01-01T00:00:01Z")
        );
    }
}
