package com.zero.pool.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.race.RaceClosedData;
import com.zero.pool.domain.core.PoolDefinition;
import com.zero.pool.domain.core.PoolLedger;
import com.zero.pool.domain.core.PoolStatus;
import com.zero.common.domain.bets.BetPoolType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class PoolLifecycleServiceTest {

    private RecordingRepository repository;
    private RecordingGateway gateway;
    private InMemoryPoolDefinitionRepository definitionRepository;
    private PoolLifecycleService service;

    @BeforeEach
    void setUp() {
        repository = new RecordingRepository();
        gateway = new RecordingGateway();
        definitionRepository = new InMemoryPoolDefinitionRepository();
        service = new PoolLifecycleService(
                repository,
                gateway,
                definitionRepository,
                Clock.fixed(Instant.parse("2025-01-01T00:05:00Z"), ZoneOffset.UTC)
        );
    }

    @Test
    void locksPoolsAndPublishesSnapshot() {
        PoolDefinition definition = PoolDefinition.create("pool-1", "race-1", BetPoolType.WIN, new BigDecimal("0.18"), new BigDecimal("5.00"), "HKD");
        definition.activate();
        definitionRepository.save(definition);

        PoolLedger ledger = PoolLedger.restore(
                "pool-1",
                "WIN",
                BigDecimal.valueOf(100),
                Map.of("1", BigDecimal.valueOf(100)),
                Map.of(),
                5L,
                PoolStatus.ACTIVE,
                null,
                "HKD",
                new BigDecimal("0.18"),
                Instant.parse("2025-01-01T00:00:00Z"),
                null
        );
        repository.saved = ledger;

        RaceClosedData event = new RaceClosedData(
                "race-1",
                List.of("pool-1"),
                Instant.parse("2025-01-01T00:05:00Z"),
                "SCHEDULED"
        );

        service.lockPools(event);

        assertThat(gateway.lastSnapshotEnvelope).isNotNull();
        PoolSnapshotData payload = gateway.lastSnapshotEnvelope.payload();
        assertThat(payload.poolId()).isEqualTo("pool-1");
        assertThat(payload.raceId()).isEqualTo("race-1");
        assertThat(payload.state()).isEqualTo("LOCKED");
        assertThat(payload.selectionTotals()).containsEntry(1, BigDecimal.valueOf(100).setScale(2));
        assertThat(payload.netTotal()).isEqualByComparingTo("82.00");
        assertThat(definitionRepository.findByPoolId("pool-1").orElseThrow().status()).isEqualTo(PoolStatus.LOCKED);
    }

    @Test
    void resolvesPoolsByRaceIdWhenRaceClosedEventOmitsPoolIds() {
        PoolDefinition definition = PoolDefinition.create("pool-1", "race-1", BetPoolType.WIN, new BigDecimal("0.18"), new BigDecimal("5.00"), "HKD");
        definition.activate();
        definitionRepository.save(definition);

        repository.saved = PoolLedger.restore(
                "pool-1",
                "WIN",
                BigDecimal.valueOf(100),
                Map.of("1", BigDecimal.valueOf(100)),
                Map.of(),
                5L,
                PoolStatus.ACTIVE,
                null,
                "HKD",
                new BigDecimal("0.18"),
                Instant.parse("2025-01-01T00:00:00Z"),
                null
        );

        service.lockPools(new RaceClosedData(
                "race-1",
                List.of(),
                Instant.parse("2025-01-01T00:05:00Z"),
                "SCHEDULED"
        ));

        assertThat(gateway.lastSnapshotEnvelope).isNotNull();
        assertThat(gateway.lastSnapshotEnvelope.payload().poolId()).isEqualTo("pool-1");
        assertThat(definitionRepository.findByPoolId("pool-1").orElseThrow().status()).isEqualTo(PoolStatus.LOCKED);
    }

    private static final class RecordingRepository implements PoolRepository {

        private PoolLedger saved;

        @Override
        public Optional<PoolLedger> findByPoolId(String poolId) {
            return Optional.ofNullable(saved);
        }

        @Override
        public void save(PoolLedger ledger) {
            this.saved = ledger;
        }
    }

    private static final class RecordingGateway implements PoolEventGateway {

        private EventEnvelope<PoolSnapshotData> lastSnapshotEnvelope;

        @Override
        public void publishPoolUpdated(EventEnvelope<com.zero.common.domain.events.pool.PoolUpdatedData> envelope) {
        }

        @Override
        public void publishPoolSnapshot(EventEnvelope<PoolSnapshotData> envelope) {
            this.lastSnapshotEnvelope = envelope;
        }

        @Override
        public void publishBetRegistered(EventEnvelope<BetRegisteredData> envelope) {
        }

        @Override
        public void publishBetRejected(EventEnvelope<com.zero.common.domain.events.bets.BetRejectedData> envelope) {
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

    private static final class InMemoryPoolDefinitionRepository implements PoolDefinitionRepository {

        private PoolDefinition definition;

        @Override
        public void save(PoolDefinition pool) {
            this.definition = pool;
        }

        @Override
        public Optional<PoolDefinition> findByPoolId(String poolId) {
            return Optional.ofNullable(definition).filter(def -> def.poolId().equals(poolId));
        }

        @Override
        public List<PoolDefinition> findByRaceId(String raceId) {
            return Optional.ofNullable(definition)
                    .filter(def -> def.raceId().equals(raceId))
                    .stream()
                    .toList();
        }
    }
}
