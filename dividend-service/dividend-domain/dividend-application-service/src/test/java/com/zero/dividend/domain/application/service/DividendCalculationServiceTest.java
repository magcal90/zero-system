package com.zero.dividend.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.common.domain.events.race.RaceRunnerResult;
import com.zero.dividend.domain.core.DividendDeclaration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class DividendCalculationServiceTest {

    private InMemoryDividendRepository repository;
    private RecordingDividendEventGateway eventGateway;
    private DividendCalculationService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryDividendRepository();
        eventGateway = new RecordingDividendEventGateway();
        service = new DividendCalculationService(repository, eventGateway);
    }

    @Test
    void emitsDividendWhenSnapshotAndResultAvailable() {
        PoolSnapshotData snapshot = new PoolSnapshotData(
                "pool-1",
                "race-1",
                new BigDecimal("10000"),
                new BigDecimal("9200"),
                Map.of(1, new BigDecimal("9200")),
                "CLOSED",
                Instant.parse("2025-01-01T00:00:00Z"),
                100L,
                "HKD"
        );
        RaceResultPublishedData result = new RaceResultPublishedData(
                "race-1",
                List.of(new RaceRunnerResult(1, "1", false)),
                List.of(),
                Instant.parse("2025-01-01T00:05:00Z"),
                "rules-v1"
        );

        service.storeSnapshot(snapshot);
        service.handleRaceResult(result);

        assertThat(eventGateway.lastEnvelope).isNotNull();
        assertThat(eventGateway.lastEnvelope.payload().poolId()).isEqualTo("pool-1");
        assertThat(repository.declarations).hasSize(1);
    }

    @Test
    void holdsRaceResultUntilSnapshotArrives() {
        RaceResultPublishedData result = new RaceResultPublishedData(
                "race-1",
                List.of(new RaceRunnerResult(1, "1", false)),
                List.of(),
                Instant.parse("2025-01-01T00:05:00Z"),
                "rules-v1"
        );

        service.handleRaceResult(result);

        assertThat(repository.pendingResult).isPresent();

        PoolSnapshotData snapshot = new PoolSnapshotData(
                "pool-1",
                "race-1",
                new BigDecimal("10000"),
                new BigDecimal("9200"),
                Map.of(1, new BigDecimal("9200")),
                "CLOSED",
                Instant.parse("2025-01-01T00:00:00Z"),
                100L,
                "HKD"
        );

        service.storeSnapshot(snapshot);

        assertThat(repository.pendingResult).isEmpty();
        assertThat(eventGateway.lastEnvelope).isNotNull();
    }

    private static final class InMemoryDividendRepository implements DividendRepository {

        private final List<PoolSnapshotData> snapshots = new ArrayList<>();
        private Optional<RaceResultPublishedData> pendingResult = Optional.empty();
        private final List<DividendDeclaration> declarations = new ArrayList<>();

        @Override
        public void saveSnapshot(PoolSnapshotData snapshot) {
            snapshots.removeIf(existing -> existing.poolId().equals(snapshot.poolId()));
            snapshots.add(snapshot);
        }

        @Override
        public List<PoolSnapshotData> findSnapshotsByRaceId(String raceId) {
            return snapshots.stream()
                    .filter(snapshot -> snapshot.raceId().equals(raceId))
                    .toList();
        }

        @Override
        public Optional<PoolSnapshotData> findSnapshotByPoolId(String poolId) {
            return snapshots.stream()
                    .filter(snapshot -> snapshot.poolId().equals(poolId))
                    .findFirst();
        }

        @Override
        public void deleteSnapshot(String poolId) {
            snapshots.removeIf(snapshot -> snapshot.poolId().equals(poolId));
        }

        @Override
        public void savePendingResult(RaceResultPublishedData result) {
            pendingResult = Optional.of(result);
        }

        @Override
        public Optional<RaceResultPublishedData> findPendingResult(String raceId) {
            return pendingResult.filter(result -> result.raceId().equals(raceId));
        }

        @Override
        public void deletePendingResult(String raceId) {
            pendingResult = pendingResult.filter(result -> !result.raceId().equals(raceId));
        }

        @Override
        public void saveDividend(DividendDeclaration declaration) {
            declarations.add(declaration);
        }
    }

    private static final class RecordingDividendEventGateway implements DividendEventGateway {

        private EventEnvelope<DividendDeclaredData> lastEnvelope;

        @Override
        public void publishDividendDeclared(EventEnvelope<DividendDeclaredData> envelope) {
            this.lastEnvelope = envelope;
        }
    }
}
