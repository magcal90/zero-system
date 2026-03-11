package com.zero.wallet.dataaccess;

import com.zero.wallet.domain.application.service.WalletReceivableRepository;
import com.zero.wallet.domain.application.service.model.WalletReceivable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
class JpaWalletReceivableRepository implements WalletReceivableRepository {

    private final ReceivableSpringDataRepository receivableRepository;

    JpaWalletReceivableRepository(ReceivableSpringDataRepository receivableRepository) {
        this.receivableRepository = receivableRepository;
    }

    @Override
    public Optional<WalletReceivable> findByIdentity(String walletId,
                                                     String betId,
                                                     String poolId,
                                                     int fromDividendVersion,
                                                     int toDividendVersion) {
        return receivableRepository.findByWalletIdAndBetIdAndPoolIdAndFromDividendVersionAndToDividendVersion(
                        walletId, betId, poolId, fromDividendVersion, toDividendVersion)
                .map(this::toDomain);
    }

    @Override
    public List<WalletReceivable> findActiveByWalletIdOrderByCreatedAtAsc(String walletId) {
        return receivableRepository.findByWalletIdAndStatusOrderByCreatedAtAsc(walletId, "ACTIVE")
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public void save(WalletReceivable receivable) {
        receivableRepository.save(new ReceivableEntity(
                receivable.receivableId(),
                receivable.accountId(),
                receivable.walletId(),
                receivable.originalAmount(),
                receivable.remainingAmount(),
                receivable.currency(),
                receivable.betId(),
                receivable.raceId(),
                receivable.poolId(),
                receivable.fromDividendVersion(),
                receivable.toDividendVersion(),
                receivable.adjustmentEventId(),
                receivable.status(),
                receivable.createdAt(),
                receivable.settledAt()
        ));
    }

    private WalletReceivable toDomain(ReceivableEntity entity) {
        return new WalletReceivable(
                entity.getReceivableId(),
                entity.getAccountId(),
                entity.getWalletId(),
                entity.getOriginalAmount(),
                entity.getRemainingAmount(),
                entity.getCurrency(),
                entity.getBetId(),
                entity.getRaceId(),
                entity.getPoolId(),
                entity.getFromDividendVersion(),
                entity.getToDividendVersion(),
                entity.getAdjustmentEventId(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getSettledAt()
        );
    }
}

