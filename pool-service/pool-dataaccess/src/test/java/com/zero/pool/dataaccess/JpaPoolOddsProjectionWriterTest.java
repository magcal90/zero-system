package com.zero.pool.dataaccess;

import com.zero.pool.domain.application.service.PoolOddsView;
import com.zero.pool.domain.application.service.PoolReconciliationView;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import({JpaPoolOddsProjectionWriter.class, JpaPoolOddsProjectionWriterTest.ClockConfig.class})
class JpaPoolOddsProjectionWriterTest {

    @Autowired
    private JpaPoolOddsProjectionWriter writer;

    @Autowired
    private PoolOddsProjectionJpaRepository repository;

    @SpringBootApplication
    static class TestApplication {
    }

    @org.springframework.boot.test.context.TestConfiguration
    static class ClockConfig {
        @org.springframework.context.annotation.Bean
        Clock testClock() {
            return Clock.systemUTC();
        }
    }

    @Test
    void writesAndFindsProjection() {
        PoolOddsView view = new PoolOddsView(
                "pool-1",
                "race-1",
                "WIN",
                new BigDecimal("100.00"),
                new BigDecimal("82.00"),
                "HKD",
                Map.of(1, new BigDecimal("12.50")),
                Instant.parse("2025-01-01T00:00:00Z")
        );

        writer.write(view);

        assertThat(writer.find("pool-1")).contains(view);
        List<PoolReconciliationView> reconciliations = writer.findByRaceId("race-1");
        assertThat(reconciliations).hasSize(1);
        assertThat(reconciliations.getFirst().oddsView().poolId()).isEqualTo("pool-1");
    }

    @Test
    void purgesExpiredRecords() {
        PoolOddsProjectionEntity entity = new PoolOddsProjectionEntity(
                "pool-expired",
                "race-2",
                "WIN",
                new BigDecimal("10.00"),
                new BigDecimal("8.20"),
                "HKD",
                Map.of(),
                Instant.parse("2025-01-01T00:00:00Z"),
                Instant.parse("2025-01-01T00:10:00Z")
        );
        repository.save(entity);

        writer.purgeExpired(Instant.parse("2025-01-01T00:11:00Z"));

        assertThat(repository.findById("pool-expired")).isEmpty();
    }
}
