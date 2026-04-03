package com.zero.wagering.dataaccess;

import com.zero.wagering.domain.application.service.PoolAvailabilityStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import({JpaPoolAvailabilitySnapshotRepository.class, JpaPoolAvailabilitySnapshotRepositoryTest.Config.class})
class JpaPoolAvailabilitySnapshotRepositoryTest {

    @Autowired
    private JpaPoolAvailabilitySnapshotRepository repository;

    @Test
    void savesAndLoadsSnapshots() {
        PoolAvailabilityStatus open = PoolAvailabilityStatus.open(
                "pool-1",
                "race-1",
                Instant.parse("2025-01-01T00:05:00Z")
        );

        repository.save(open);

        List<PoolAvailabilityStatus> loaded = repository.findAll();
        assertThat(loaded).hasSize(1);
        assertThat(loaded.getFirst()).isEqualTo(open);
        assertThat(repository.findByPoolId("pool-1")).contains(open);
        assertThat(repository.findByPoolId("missing")).isEmpty();
    }

    @org.springframework.boot.SpringBootConfiguration
    @org.springframework.boot.autoconfigure.EnableAutoConfiguration
    @org.springframework.boot.persistence.autoconfigure.EntityScan(basePackageClasses = PoolAvailabilityEntity.class)
    static class Config {
    }
}
