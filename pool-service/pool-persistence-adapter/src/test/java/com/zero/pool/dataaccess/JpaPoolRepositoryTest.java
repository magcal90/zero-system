package com.zero.pool.dataaccess;

import com.zero.pool.domain.core.PoolLedger;
import com.zero.pool.domain.core.PoolSnapshot;
import com.zero.common.domain.bets.CanonicalSelectionRef;
import org.junit.jupiter.api.BeforeEach;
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

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers(disabledWithoutDocker = true)
@Import(JpaPoolRepository.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class JpaPoolRepositoryTest {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("pool_service")
            .withUsername("pool_user")
            .withPassword("pool_pass");

    @DynamicPropertySource
    static void registerDatasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "update");
    }

    @Autowired
    private JpaPoolRepository repository;

    @Autowired
    private PoolLedgerJpaRepository jpaRepository;

    @SpringBootApplication
    static class JpaFixtureApplication {
    }

    @BeforeEach
    void clearRepositoryState() {
        jpaRepository.deleteAll();
    }

    @Test
    void savesAndLoadsLedger() {
        PoolLedger ledger = PoolLedger.create("pool-1", "WIN");
        ledger.recordStake(1, new BigDecimal("10.50"), "HKD", Instant.parse("2025-01-01T00:00:00Z"));

        repository.save(ledger);

        PoolLedger reloaded = repository.findByPoolId("pool-1").orElseThrow();
        PoolSnapshot snapshot = reloaded.snapshot();

        assertThat(snapshot.totalStake()).isEqualByComparingTo("10.50");
        assertThat(snapshot.selectionTotals()).containsEntry("1", new BigDecimal("10.50"));
        assertThat(snapshot.selectionRefTotals())
                .containsEntry(new CanonicalSelectionRef(1L, 0L, 0L, 0L, false), new BigDecimal("10.50"));
    }

    @Test
    void updatesExistingLedgerTotals() {
        PoolLedger ledger = PoolLedger.create("pool-2", "WIN");
        ledger.recordStake(7, new BigDecimal("5.00"), "HKD", Instant.parse("2025-01-01T00:00:00Z"));
        repository.save(ledger);

        PoolLedger existing = repository.findByPoolId("pool-2").orElseThrow();
        existing.recordStake(7, new BigDecimal("1.50"), null, Instant.parse("2025-01-01T00:05:00Z"));
        repository.save(existing);

        PoolLedger updated = repository.findByPoolId("pool-2").orElseThrow();
        PoolSnapshot snapshot = updated.snapshot();

        assertThat(snapshot.totalStake()).isEqualByComparingTo("6.50");
        assertThat(snapshot.selectionTotals())
                .containsEntry("7", new BigDecimal("6.50"));
        assertThat(snapshot.selectionRefTotals())
                .containsEntry(new CanonicalSelectionRef(64L, 0L, 0L, 0L, false), new BigDecimal("6.50"));
    }

    @Test
    void returnsEmptyForUnknownPoolId() {
        assertThat(repository.findByPoolId("missing-pool")).isEmpty();
    }
}
