package com.zero.pool.dataaccess;

import com.zero.pool.domain.application.service.PoolRepository;
import com.zero.pool.domain.core.PoolLedger;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
class JpaPoolRepository implements PoolRepository {

    private final PoolLedgerJpaRepository jpaRepository;

    JpaPoolRepository(PoolLedgerJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<PoolLedger> findByPoolId(String poolId) {
        return jpaRepository.findById(poolId)
                .map(this::toDomain);
    }

    @Override
    public void save(PoolLedger ledger) {
        PoolLedgerEntity entity = new PoolLedgerEntity(
                ledger.snapshot().poolId(),
                ledger.snapshot().poolType(),
                ledger.snapshot().totalStake(),
                ledger.snapshot().selectionTotals(),
                ledger.snapshot().updatedAt()
        );
        jpaRepository.save(entity);
    }

    private PoolLedger toDomain(PoolLedgerEntity entity) {
        return PoolLedger.restore(
                entity.getPoolId(),
                entity.getPoolType(),
                entity.getTotalStake(),
                entity.getSelectionTotals(),
                entity.getUpdatedAt()
        );
    }
}
