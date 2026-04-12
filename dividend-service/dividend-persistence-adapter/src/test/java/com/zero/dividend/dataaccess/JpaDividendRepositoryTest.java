package com.zero.dividend.dataaccess;

import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.common.domain.events.race.RaceRunnerResult;
import com.zero.dividend.domain.core.DividendDeclaration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers(disabledWithoutDocker = true)
@Import(JpaDividendRepository.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class JpaDividendRepositoryTest {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("dividend_service")
            .withUsername("dividend_user")
            .withPassword("dividend_pass");

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "update");
    }

    @Autowired
    private JpaDividendRepository repository;

    @SpringBootApplication
    static class JpaFixtureApplication {
    }

    @Test
    void persistsSnapshotAndPendingResult() {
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
        repository.saveSnapshot(snapshot);

        RaceResultPublishedData result = new RaceResultPublishedData(
                "race-1",
                List.of(new RaceRunnerResult(1, "1", false)),
                List.of(),
                Instant.parse("2025-01-01T00:05:00Z"),
                "rules-v1"
        );
        repository.savePendingResult(result);

        assertThat(repository.findSnapshotByPoolId("pool-1")).isPresent();
        assertThat(repository.findPendingResult("race-1")).isPresent();
    }

    @Test
    void storesDividendDeclaration() {
        DividendDeclaration declaration = new DividendDeclaration(
                "pool-1",
                "race-1",
                Instant.parse("2025-01-01T00:10:00Z"),
                Map.of(1, new BigDecimal("12.30")),
                "rules-v1",
                "WHOLE_DOLLAR_DOWN",
                "HKD",
                BigDecimal.ZERO,
                false
        );

        repository.saveDividend(declaration);

        assertThat(repository.findSnapshotsByRaceId("race-1")).isEmpty();
        assertThat(repository.hasDeclaredDividend("pool-1", "race-1")).isTrue();
    }
}
