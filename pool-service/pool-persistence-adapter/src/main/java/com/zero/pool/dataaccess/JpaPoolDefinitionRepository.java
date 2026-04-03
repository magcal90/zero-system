package com.zero.pool.dataaccess;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.pool.domain.application.service.PoolDefinitionRepository;
import com.zero.pool.domain.core.PoolDefinition;
import com.zero.pool.domain.core.PoolStatus;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
class JpaPoolDefinitionRepository implements PoolDefinitionRepository {

    private final PoolDefinitionJpaRepository jpaRepository;

    JpaPoolDefinitionRepository(PoolDefinitionJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void save(PoolDefinition pool) {
        PoolDefinitionEntity entity = new PoolDefinitionEntity(
                pool.poolId(),
                pool.raceId(),
                pool.poolType().name(),
                pool.status().name(),
                pool.commissionRate(),
                pool.minimumStake(),
                pool.currency(),
                pool.createdAt(),
                pool.updatedAt()
        );
        jpaRepository.save(entity);
    }

    @Override
    public Optional<PoolDefinition> findByPoolId(String poolId) {
        return jpaRepository.findById(poolId).map(this::toDomain);
    }

    @Override
    public List<PoolDefinition> findByRaceId(String raceId) {
        return jpaRepository.findByRaceId(raceId).stream()
                .map(this::toDomain)
                .toList();
    }

    private PoolDefinition toDomain(PoolDefinitionEntity entity) {
        PoolStatus status = entity.getStatus() == null ? PoolStatus.DRAFT : PoolStatus.valueOf(entity.getStatus());
        return PoolDefinition.restore(
                entity.getPoolId(),
                entity.getRaceId(),
                BetPoolType.valueOf(entity.getPoolType()),
                status,
                entity.getCommissionRate(),
                entity.getMinimumStake(),
                entity.getCurrency(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
