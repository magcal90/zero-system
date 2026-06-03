package com.zero.settlement.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.common.domain.events.race.RaceRunnerResult;
import com.zero.settlement.domain.core.resulting.DividendCalculator;
import com.zero.settlement.domain.application.service.model.DividendRecord;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ResultingCoordinationServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2025-01-02T00:00:00Z");

    @Test
    void declaresWhenRaceResultArrivesAfterSnapshot() {
        RecordingInputRepository inputRepository = new RecordingInputRepository();
        RecordingDividendRepository dividendRepository = new RecordingDividendRepository();
        RecordingSettlementEventGateway gateway = new RecordingSettlementEventGateway();
        ResultingCoordinationService service = service(inputRepository, dividendRepository, gateway, true);

        service.storeSnapshot(snapshot("pool-1", "race-1"));
        assertThat(gateway.declaredEvents).isEmpty();

        service.storeRaceResult(result("race-1"));

        assertThat(gateway.declaredEvents).hasSize(1);
        assertThat(inputRepository.hasDeclaredDividend("pool-1", "race-1")).isTrue();
    }

    @Test
    void declaresWhenSnapshotArrivesAfterRaceResult() {
        RecordingInputRepository inputRepository = new RecordingInputRepository();
        RecordingDividendRepository dividendRepository = new RecordingDividendRepository();
        RecordingSettlementEventGateway gateway = new RecordingSettlementEventGateway();
        ResultingCoordinationService service = service(inputRepository, dividendRepository, gateway, true);

        service.storeRaceResult(result("race-2"));
        service.storeSnapshot(snapshot("pool-2", "race-2"));

        assertThat(gateway.declaredEvents).hasSize(1);
        assertThat(gateway.declaredEvents.getFirst().payload().poolId()).isEqualTo("pool-2");
    }

    @Test
    void doesNotDeclareTwiceForSamePoolAndRace() {
        RecordingInputRepository inputRepository = new RecordingInputRepository();
        RecordingDividendRepository dividendRepository = new RecordingDividendRepository();
        RecordingSettlementEventGateway gateway = new RecordingSettlementEventGateway();
        ResultingCoordinationService service = service(inputRepository, dividendRepository, gateway, true);

        service.storeSnapshot(snapshot("pool-3", "race-3"));
        service.storeRaceResult(result("race-3"));
        service.storeRaceResult(result("race-3"));

        assertThat(gateway.declaredEvents).hasSize(1);
    }

    @Test
    void storesInputsButDoesNotMarkDeclaredWhenPublisherDisabled() {
        RecordingInputRepository inputRepository = new RecordingInputRepository();
        RecordingDividendRepository dividendRepository = new RecordingDividendRepository();
        RecordingSettlementEventGateway gateway = new RecordingSettlementEventGateway();
        ResultingCoordinationService service = service(inputRepository, dividendRepository, gateway, false);

        service.storeSnapshot(snapshot("pool-4", "race-4"));
        service.storeRaceResult(result("race-4"));

        assertThat(inputRepository.findSnapshotsByRaceId("race-4")).hasSize(1);
        assertThat(inputRepository.findRaceResult("race-4")).isPresent();
        assertThat(inputRepository.hasDeclaredDividend("pool-4", "race-4")).isFalse();
        assertThat(gateway.declaredEvents).isEmpty();
    }

    private ResultingCoordinationService service(RecordingInputRepository inputRepository,
                                                RecordingDividendRepository dividendRepository,
                                                RecordingSettlementEventGateway gateway,
                                                boolean publisherEnabled) {
        DividendDeclarationService declarationService = new DividendDeclarationService(
                dividendRepository,
                gateway,
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC)
        );
        ResultingDeclarationService resulting = new ResultingDeclarationService(
                new DividendCalculator(),
                declarationService,
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC),
                publisherEnabled
        );
        return new ResultingCoordinationService(inputRepository, resulting);
    }

    private PoolSnapshotData snapshot(String poolId, String raceId) {
        return new PoolSnapshotData(
                poolId,
                raceId,
                "WIN",
                new BigDecimal("9200.00"),
                new BigDecimal("9200.00"),
                Map.of(2, new BigDecimal("4000.00")),
                "CLOSED",
                FIXED_NOW,
                1L,
                "HKD",
                BigDecimal.ZERO
        );
    }

    private RaceResultPublishedData result(String raceId) {
        return new RaceResultPublishedData(
                raceId,
                List.of(new RaceRunnerResult(1, "2", false)),
                List.of(),
                FIXED_NOW,
                "result-v1"
        );
    }

    private static final class RecordingInputRepository implements ResultingInputRepository {

        private final Map<String, PoolSnapshotData> snapshots = new java.util.LinkedHashMap<>();
        private final Map<String, RaceResultPublishedData> results = new java.util.LinkedHashMap<>();
        private final List<String> declared = new ArrayList<>();

        @Override
        public void saveSnapshot(PoolSnapshotData snapshot) {
            snapshots.put(snapshot.poolId(), snapshot);
        }

        @Override
        public void saveRaceResult(RaceResultPublishedData result) {
            results.put(result.raceId(), result);
        }

        @Override
        public Optional<RaceResultPublishedData> findRaceResult(String raceId) {
            return Optional.ofNullable(results.get(raceId));
        }

        @Override
        public List<PoolSnapshotData> findSnapshotsByRaceId(String raceId) {
            return snapshots.values().stream()
                    .filter(snapshot -> snapshot.raceId().equals(raceId))
                    .toList();
        }

        @Override
        public boolean hasDeclaredDividend(String poolId, String raceId) {
            return declared.contains(poolId + ":" + raceId);
        }

        @Override
        public void markDividendDeclared(String poolId, String raceId) {
            declared.add(poolId + ":" + raceId);
        }
    }

    private static final class RecordingDividendRepository implements DividendRepository {

        private final List<DividendRecord> savedRecords = new ArrayList<>();

        @Override
        public void save(DividendRecord record) {
            savedRecords.add(record);
        }
    }

    private static final class RecordingSettlementEventGateway implements SettlementEventGateway {

        private final List<EventEnvelope<DividendDeclaredData>> declaredEvents = new ArrayList<>();

        @Override
        public void publishBetSettled(EventEnvelope<com.zero.common.domain.events.bets.BetSettledData> envelope) {
            // not used in this test
        }

        @Override
        public void publishSettlementCompleted(EventEnvelope<com.zero.common.domain.events.settlement.SettlementCompletedData> envelope) {
            // not used in this test
        }

        @Override
        public void publishDividendDeclared(EventEnvelope<DividendDeclaredData> envelope) {
            declaredEvents.add(envelope);
        }
    }
}
