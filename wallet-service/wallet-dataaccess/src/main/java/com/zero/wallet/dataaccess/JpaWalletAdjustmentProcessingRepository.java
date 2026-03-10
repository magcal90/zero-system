package com.zero.wallet.dataaccess;

import com.zero.wallet.domain.application.service.WalletAdjustmentProcessingRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;

@Repository
class JpaWalletAdjustmentProcessingRepository implements WalletAdjustmentProcessingRepository {

    private final AdjustmentProcessingSpringDataRepository repository;

    JpaWalletAdjustmentProcessingRepository(AdjustmentProcessingSpringDataRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean isProcessed(String adjustmentIdentity) {
        return repository.existsById(adjustmentIdentity);
    }

    @Override
    public void markProcessed(String adjustmentIdentity, String walletId, String adjustmentEventId) {
        if (repository.existsById(adjustmentIdentity)) {
            return;
        }
        repository.save(new AdjustmentProcessingEntity(
                adjustmentIdentity,
                walletId,
                adjustmentEventId,
                Instant.now()
        ));
    }
}

