package com.zero.pool.domain.application.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PoolReconciliationServiceTest {

    @Test
    void marksEntriesStaleWhenExpired() {
        PoolOddsView view = new PoolOddsView(
                "pool-1",
                "race-1",
                "WIN",
                BigDecimal.TEN,
                BigDecimal.valueOf(8.2),
                "HKD",
                java.util.Map.of(),
                Instant.parse("2025-01-01T00:00:00Z")
        );
        PoolReconciliationViewRepository repository = new InMemoryRepo(List.of(
                new PoolReconciliationView(view, Instant.parse("2025-01-01T00:05:00Z"))
        ));
        PoolReconciliationService service = new PoolReconciliationService(repository, Clock.fixed(
                Instant.parse("2025-01-01T00:06:00Z"), java.time.ZoneOffset.UTC));

        List<PoolReconciliationService.PoolReconciliationRecord> records = service.reconcileRace("race-1");

        assertThat(records).hasSize(1);
        assertThat(records.getFirst().stale()).isTrue();
    }

    private static final class InMemoryRepo implements PoolReconciliationViewRepository {
        private final List<PoolReconciliationView> views;

        private InMemoryRepo(List<PoolReconciliationView> views) {
            this.views = views;
        }

        @Override
        public List<PoolReconciliationView> findByRaceId(String raceId) {
            return views;
        }

        @Override
        public void purgeExpired(Instant now) {
        }
    }
}
