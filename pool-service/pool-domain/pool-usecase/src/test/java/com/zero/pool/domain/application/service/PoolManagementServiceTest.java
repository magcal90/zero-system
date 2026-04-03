package com.zero.pool.domain.application.service;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.pool.domain.core.PoolDefinition;
import com.zero.pool.domain.core.PoolStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class PoolManagementServiceTest {

    private final InMemoryPoolDefinitionRepository repository = new InMemoryPoolDefinitionRepository();
    private final PoolManagementService service = new PoolManagementService(repository);

    @Test
    void createsAndActivatesPool() {
        PoolManagementService.CreatePoolCommand command = new PoolManagementService.CreatePoolCommand(
                "pool-1",
                "race-1",
                BetPoolType.WIN,
                new BigDecimal("0.18"),
                new BigDecimal("5.00"),
                "HKD"
        );

        PoolDefinition created = service.create(command);
        assertThat(created.status()).isEqualTo(PoolStatus.DRAFT);

        PoolDefinition activated = service.activate("pool-1");
        assertThat(activated.status()).isEqualTo(PoolStatus.ACTIVE);
        assertThat(repository.store.get("pool-1").status()).isEqualTo(PoolStatus.ACTIVE);
    }

    private static final class InMemoryPoolDefinitionRepository implements PoolDefinitionRepository {

        private final Map<String, PoolDefinition> store = new HashMap<>();

        @Override
        public void save(PoolDefinition pool) {
            store.put(pool.poolId(), pool);
        }

        @Override
        public Optional<PoolDefinition> findByPoolId(String poolId) {
            return Optional.ofNullable(store.get(poolId));
        }

        @Override
        public List<PoolDefinition> findByRaceId(String raceId) {
            return store.values().stream()
                    .filter(definition -> definition.raceId().equals(raceId))
                    .toList();
        }
    }
}
