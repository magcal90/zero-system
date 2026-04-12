package com.zero.pool.dataaccess;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.pool.domain.core.PoolDefinition;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(JpaPoolDefinitionRepository.class)
class JpaPoolDefinitionRepositoryTest {

    @Autowired
    private JpaPoolDefinitionRepository repository;

    @SpringBootApplication
    static class JpaFixtureApplication {
    }

    @Test
    void savesAndLoadsDefinition() {
        PoolDefinition definition = PoolDefinition.create(
                "pool-1",
                "race-1",
                BetPoolType.WIN,
                new BigDecimal("0.18"),
                new BigDecimal("1.00"),
                "HKD"
        );

        repository.save(definition);

        PoolDefinition loaded = repository.findByPoolId("pool-1").orElseThrow();
        assertThat(loaded.poolId()).isEqualTo("pool-1");
        assertThat(loaded.poolType()).isEqualTo(BetPoolType.WIN);
        assertThat(repository.findByRaceId("race-1")).extracting(PoolDefinition::poolId).containsExactly("pool-1");

        loaded.updateCommission(new BigDecimal("0.15"));
        repository.save(loaded);

        PoolDefinition updated = repository.findByPoolId("pool-1").orElseThrow();
        assertThat(updated.commissionRate()).isEqualByComparingTo("0.15");
    }
}
