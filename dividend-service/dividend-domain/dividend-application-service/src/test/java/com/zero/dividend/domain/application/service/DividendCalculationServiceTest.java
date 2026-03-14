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
                "WIN",
                new BigDecimal("10000"),
                new BigDecimal("9200"),
                Map.of(1, new BigDecimal("9200")),
                "CLOSED",
                Instant.parse("2025-01-01T00:00:00Z"),
                100L,
                "HKD",
                new BigDecimal("0.18")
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
        assertThat(eventGateway.lastEnvelope.payload().carryForward()).isFalse();
        assertThat(eventGateway.lastEnvelope.payload().dividends()).isNotEmpty();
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
                "WIN",
                new BigDecimal("10000"),
                new BigDecimal("9200"),
                Map.of(1, new BigDecimal("9200")),
                "CLOSED",
                Instant.parse("2025-01-01T00:00:00Z"),
                100L,
                "HKD",
                new BigDecimal("0.18")
        );

        service.storeSnapshot(snapshot);

        assertThat(repository.pendingResult).isPresent();
        assertThat(eventGateway.lastEnvelope).isNotNull();
        assertThat(eventGateway.lastEnvelope.payload().carryForward()).isFalse();
    }

    @Test
    void retainsRaceResultForSnapshotsThatArriveAfterInitialDeclaration() {
        PoolSnapshotData winSnapshot = new PoolSnapshotData(
                "pool-win",
                "race-late",
                "WIN",
                new BigDecimal("10000"),
                new BigDecimal("9200"),
                Map.of(1, new BigDecimal("9200")),
                "LOCKED",
                Instant.parse("2025-01-01T00:00:00Z"),
                100L,
                "HKD",
                new BigDecimal("0.18")
        );
        PoolSnapshotData placeSnapshot = new PoolSnapshotData(
                "pool-place",
                "race-late",
                "PLACE",
                new BigDecimal("12000"),
                new BigDecimal("9800"),
                Map.of(1, new BigDecimal("5000"), 2, new BigDecimal("3000"), 3, new BigDecimal("1800")),
                "LOCKED",
                Instant.parse("2025-01-01T00:00:10Z"),
                200L,
                "HKD",
                new BigDecimal("0.18")
        );
        RaceResultPublishedData result = new RaceResultPublishedData(
                "race-late",
                List.of(
                        new RaceRunnerResult(1, "1", false),
                        new RaceRunnerResult(2, "2", false),
                        new RaceRunnerResult(3, "3", false)
                ),
                List.of(),
                Instant.parse("2025-01-01T00:05:00Z"),
                "rules-v1"
        );

        service.storeSnapshot(winSnapshot);
        service.handleRaceResult(result);
        service.storeSnapshot(placeSnapshot);

        assertThat(repository.pendingResult).isPresent();
        assertThat(repository.declarations)
                .extracting(DividendDeclaration::poolId)
                .containsExactlyInAnyOrder("pool-win", "pool-place");
        assertThat(eventGateway.publishedCount).isEqualTo(2);
    }

    @Test
    void appliesDeadHeatAdjustmentForWinPool() {
        PoolSnapshotData snapshot = new PoolSnapshotData(
                "pool-win",
                "race-win",
                "WIN",
                new BigDecimal("40000"),
                new BigDecimal("34000"),
                Map.of(1, new BigDecimal("750"), 2, new BigDecimal("750")),
                "LOCKED",
                Instant.parse("2025-01-01T00:00:00Z"),
                200L,
                "HKD",
                new BigDecimal("0.15")
        );
        service.storeSnapshot(snapshot);

        RaceResultPublishedData result = new RaceResultPublishedData(
                "race-win",
                List.of(
                        new RaceRunnerResult(1, "1", true),
                        new RaceRunnerResult(1, "2", true)
                ),
                List.of(),
                Instant.parse("2025-01-01T00:05:00Z"),
                "rules-v1"
        );

        service.handleRaceResult(result);

        DividendDeclaredData payload = eventGateway.lastEnvelope.payload();
        assertThat(payload.dividends()).containsEntry(1, new BigDecimal("11.00"));
        assertThat(payload.dividends()).containsEntry(2, new BigDecimal("11.00"));
        assertThat(payload.resultVersion()).isEqualTo(1);
        assertThat(payload.dividendVersion()).isEqualTo(1);
        assertThat(payload.previousDividendVersion()).isZero();
    }

    @Test
    void carriesForwardWhenNoWinningUnitsBacked() {
        PoolSnapshotData snapshot = new PoolSnapshotData(
                "pool-carry",
                "race-carry",
                "WIN",
                new BigDecimal("20000"),
                new BigDecimal("17000"),
                Map.of(),
                "LOCKED",
                Instant.parse("2025-01-01T00:00:00Z"),
                50L,
                "HKD",
                new BigDecimal("0.15")
        );
        service.storeSnapshot(snapshot);

        RaceResultPublishedData result = new RaceResultPublishedData(
                "race-carry",
                List.of(new RaceRunnerResult(1, "7", false)),
                List.of(),
                Instant.parse("2025-01-01T00:05:00Z"),
                "rules-v1"
        );

        service.handleRaceResult(result);

        DividendDeclaredData payload = eventGateway.lastEnvelope.payload();
        assertThat(payload.dividends()).isEmpty();
        assertThat(payload.carryForward()).isTrue();
        assertThat(payload.carryForwardAmount()).isEqualByComparingTo("17000");
        assertThat(payload.resultVersion()).isEqualTo(1);
        assertThat(payload.dividendVersion()).isEqualTo(1);
        assertThat(payload.previousDividendVersion()).isZero();
    }

    @Test
    void ignoresDuplicateReplayAfterDividendAlreadyDeclared() {
        PoolSnapshotData snapshot = new PoolSnapshotData(
                "pool-dup",
                "race-dup",
                "WIN",
                new BigDecimal("10000"),
                new BigDecimal("9200"),
                Map.of(1, new BigDecimal("9200")),
                "CLOSED",
                Instant.parse("2025-01-01T00:00:00Z"),
                100L,
                "HKD",
                new BigDecimal("0.18")
        );
        RaceResultPublishedData result = new RaceResultPublishedData(
                "race-dup",
                List.of(new RaceRunnerResult(1, "1", false)),
                List.of(),
                Instant.parse("2025-01-01T00:05:00Z"),
                "rules-v1"
        );

        service.storeSnapshot(snapshot);
        service.handleRaceResult(result);

        service.storeSnapshot(snapshot);
        service.handleRaceResult(result);

        assertThat(repository.declarations).hasSize(1);
        assertThat(eventGateway.publishedCount).isEqualTo(1);
        assertThat(repository.findSnapshotByPoolId("pool-dup")).isEmpty();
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

        @Override
        public boolean hasDeclaredDividend(String poolId, String raceId) {
            return declarations.stream()
                    .anyMatch(declaration -> declaration.poolId().equals(poolId)
                            && declaration.raceId().equals(raceId));
        }
    }

    private static final class RecordingDividendEventGateway implements DividendEventGateway {

        private EventEnvelope<DividendDeclaredData> lastEnvelope;
        private int publishedCount;

        @Override
        public void publishDividendDeclared(EventEnvelope<DividendDeclaredData> envelope) {
            this.lastEnvelope = envelope;
            this.publishedCount++;
        }
    }
}
