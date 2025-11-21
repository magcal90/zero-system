package com.zero.wagering.application.pool;

import com.zero.wagering.domain.application.service.PoolAvailabilitySnapshotRepository;
import com.zero.wagering.domain.application.service.PoolAvailabilityStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Exposes the persisted pool availability snapshots to adapters (REST, gRPC, etc.).
 */
@Service
public class PoolAvailabilityQueryService {

    private final PoolAvailabilitySnapshotRepository snapshotRepository;

    public PoolAvailabilityQueryService(PoolAvailabilitySnapshotRepository snapshotRepository) {
        this.snapshotRepository = snapshotRepository;
    }

    public Optional<PoolAvailabilityStatus> findByPoolId(String poolId) {
        if (poolId == null || poolId.isBlank()) {
            return Optional.empty();
        }
        return snapshotRepository.findByPoolId(poolId);
    }

    public List<PoolAvailabilityStatus> findAll() {
        return snapshotRepository.findAll();
    }
}
