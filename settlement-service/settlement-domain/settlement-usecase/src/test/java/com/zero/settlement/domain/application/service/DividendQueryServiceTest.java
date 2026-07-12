package com.zero.settlement.domain.application.service;

import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.settlement.domain.application.service.model.DividendRecord;
import com.zero.settlement.domain.core.resulting.DividendDeclarationLine;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class DividendQueryServiceTest {

    @Test
    void returnsPortalCompatibleDividendsByRace() {
        Instant declaredAt = Instant.parse("2026-05-31T00:00:00Z");
        List<DividendRecord> dividendRecords = List.of(
                new DividendRecord(
                        "dividend-1", "pool-1", "race-1", declaredAt,
                        Map.of(1, new BigDecimal("2.05")), "v1", "DOWN", "HKD",
                        BigDecimal.ZERO, false,
                        List.of(
                                new DividendDeclarationLine(
                                        "WIN:1",
                                        new BigDecimal("1.00000000"),
                                        new BigDecimal("1.00000000"),
                                        new BigDecimal("10.00"),
                                        new BigDecimal("2.05000000"),
                                        new BigDecimal("2.05"),
                                        new BigDecimal("20.50"),
                                        BigDecimal.ZERO,
                                        BigDecimal.ZERO,
                                        "PAYABLE"
                                ),
                                new DividendDeclarationLine(
                                        "WIN:2",
                                        new BigDecimal("0.00000000"),
                                        BigDecimal.ZERO,
                                        BigDecimal.ZERO,
                                        BigDecimal.ZERO,
                                        BigDecimal.ZERO,
                                        BigDecimal.ZERO,
                                        BigDecimal.ZERO,
                                        BigDecimal.ZERO,
                                        "UNBACKED"
                                )
                        ),
                        "PAYABLE"
                )
        );
        List<PoolSnapshotData> snapshots = List.of(
                new PoolSnapshotData(
                        "pool-1", "race-1", "WIN", BigDecimal.TEN, BigDecimal.TEN,
                        Map.of(1, BigDecimal.TEN), "CLOSED", declaredAt, 1L, "HKD", BigDecimal.ZERO
                )
        );

        DividendQueryService.RaceDividendSnapshot snapshot =
                new DividendQueryService(
                        new StubDividendRepository(dividendRecords),
                        new StubResultingInputRepository(snapshots)
                )
                        .getRaceDividendSnapshot("race-1");

        assertThat(snapshot.dividendsByType()).containsEntry("WIN", "2.05");
        assertThat(snapshot.declarations()).singleElement()
                .satisfies(declaration -> {
                    assertThat(declaration.poolType()).isEqualTo("WIN");
                    assertThat(declaration.dividends()).containsEntry(1, new BigDecimal("2.05"));
                    assertThat(declaration.poolOutcome()).isEqualTo("PAYABLE");
                    assertThat(declaration.resultRows()).extracting(DividendDeclarationLine::status)
                            .containsExactly("PAYABLE", "UNBACKED");
                });
    }

    private record StubDividendRepository(List<DividendRecord> records) implements DividendRepository {

        @Override
        public void save(DividendRecord record) {
            throw new UnsupportedOperationException("not used");
        }

        @Override
        public List<DividendRecord> findByRaceId(String raceId) {
            return records;
        }
    }

    private record StubResultingInputRepository(List<PoolSnapshotData> snapshots) implements ResultingInputRepository {

        @Override
        public void saveSnapshot(PoolSnapshotData snapshot) {
            throw new UnsupportedOperationException("not used");
        }

        @Override
        public void saveRaceResult(RaceResultPublishedData result) {
            throw new UnsupportedOperationException("not used");
        }

        @Override
        public Optional<RaceResultPublishedData> findRaceResult(String raceId) {
            return Optional.empty();
        }

        @Override
        public List<PoolSnapshotData> findSnapshotsByRaceId(String raceId) {
            return snapshots;
        }

        @Override
        public boolean hasDeclaredDividend(String poolId, String raceId) {
            return false;
        }

        @Override
        public void markDividendDeclared(String poolId, String raceId) {
            throw new UnsupportedOperationException("not used");
        }
    }
}
