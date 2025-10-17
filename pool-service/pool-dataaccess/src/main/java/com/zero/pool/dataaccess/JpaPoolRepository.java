package com.zero.pool.dataaccess;

import com.zero.pool.domain.application.service.PoolRepository;
import com.zero.pool.domain.core.PoolLedger;
import com.zero.pool.domain.core.PoolSnapshot;
import com.zero.pool.domain.core.PoolStatus;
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
        PoolSnapshot snapshot = ledger.snapshot();
        PoolLedgerEntity entity = new PoolLedgerEntity(
                snapshot.poolId(),
                snapshot.poolType(),
                snapshot.totalStake(),
                snapshot.status().name(),
                snapshot.selectionTotals(),
                snapshot.totalBets(),
                snapshot.raceId(),
                snapshot.currency(),
                snapshot.commissionRate(),
                snapshot.updatedAt(),
                snapshot.lockedAt()
        );
        jpaRepository.save(entity);
    }

    private PoolLedger toDomain(PoolLedgerEntity entity) {
        PoolStatus status = entity.getStatus() == null
                ? PoolStatus.ACTIVE
                : PoolStatus.valueOf(entity.getStatus());
        return PoolLedger.restore(
                entity.getPoolId(),
                entity.getPoolType(),
                entity.getTotalStake(),
                entity.getSelectionTotals(),
                entity.getTotalBets() == null ? 0L : entity.getTotalBets(),
                status,
                entity.getRaceId(),
                entity.getCurrency(),
                entity.getCommissionRate(),
                entity.getUpdatedAt(),
                entity.getLockedAt()
        );
    }
}
