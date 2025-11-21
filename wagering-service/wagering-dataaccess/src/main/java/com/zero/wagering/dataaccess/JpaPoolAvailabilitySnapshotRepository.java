package com.zero.wagering.dataaccess;

import com.zero.wagering.domain.application.service.PoolAvailabilitySnapshotRepository;
import com.zero.wagering.domain.application.service.PoolAvailabilityStatus;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

@Repository
class JpaPoolAvailabilitySnapshotRepository implements PoolAvailabilitySnapshotRepository {

    private final PoolAvailabilityJpaRepository repository;

    JpaPoolAvailabilitySnapshotRepository(PoolAvailabilityJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<PoolAvailabilityStatus> findAll() {
        return repository.findAll().stream()
                .map(PoolAvailabilityEntity::toStatus)
                .toList();
    }

    @Override
    public java.util.Optional<PoolAvailabilityStatus> findByPoolId(String poolId) {
        if (poolId == null || poolId.isBlank()) {
            return java.util.Optional.empty();
        }
        return repository.findById(poolId).map(PoolAvailabilityEntity::toStatus);
    }

    @Override
    public void save(PoolAvailabilityStatus status) {
        Instant now = Instant.now();
        repository.save(PoolAvailabilityEntity.fromStatus(status, now));
    }

    @Override
    public void saveAll(Collection<PoolAvailabilityStatus> statuses) {
        if (statuses == null || statuses.isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        List<PoolAvailabilityEntity> entities = statuses.stream()
                .map(status -> PoolAvailabilityEntity.fromStatus(status, now))
                .toList();
        repository.saveAll(entities);
    }
}
