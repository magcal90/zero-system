package com.zero.pool.dataaccess;

import com.zero.common.domain.bets.CanonicalSelectionRef;
import com.zero.pool.domain.application.service.PoolRepository;
import com.zero.pool.domain.core.PoolLedger;
import com.zero.pool.domain.core.PoolSnapshot;
import com.zero.pool.domain.core.PoolStatus;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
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
                encodeSelectionRefTotals(snapshot.selectionRefTotals()),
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
                decodeSelectionRefTotals(entity.getSelectionRefTotals()),
                entity.getTotalBets() == null ? 0L : entity.getTotalBets(),
                status,
                entity.getRaceId(),
                entity.getCurrency(),
                entity.getCommissionRate(),
                entity.getUpdatedAt(),
                entity.getLockedAt()
        );
    }

    private Map<String, BigDecimal> encodeSelectionRefTotals(Map<CanonicalSelectionRef, BigDecimal> selectionRefTotals) {
        Map<String, BigDecimal> encoded = new LinkedHashMap<>();
        if (selectionRefTotals == null) {
            return encoded;
        }
        selectionRefTotals.forEach((selectionRef, total) -> {
            if (selectionRef != null && total != null) {
                encoded.put(selectionRef.selectionMask1() + "|" + selectionRef.selectionMask2() + "|"
                        + selectionRef.selectionMask3() + "|" + selectionRef.selectionMask4(), total);
            }
        });
        return encoded;
    }

    private Map<CanonicalSelectionRef, BigDecimal> decodeSelectionRefTotals(Map<String, BigDecimal> encoded) {
        Map<CanonicalSelectionRef, BigDecimal> decoded = new LinkedHashMap<>();
        if (encoded == null) {
            return decoded;
        }
        encoded.forEach((key, total) -> {
            if (key == null || key.isBlank() || total == null) {
                return;
            }
            String[] parts = key.split("\\|");
            if (parts.length != 4) {
                return;
            }
            try {
                long mask1 = Long.parseLong(parts[0]);
                long mask2 = Long.parseLong(parts[1]);
                long mask3 = Long.parseLong(parts[2]);
                long mask4 = Long.parseLong(parts[3]);
                decoded.put(new CanonicalSelectionRef(mask1, mask2, mask3, mask4, mask2 != 0L || mask3 != 0L || mask4 != 0L), total);
            } catch (IllegalArgumentException ignored) {
                // ignore malformed legacy data
            }
        });
        return decoded;
    }
}
