package com.zero.wagering.domain.application.service;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Persists the latest pool availability snapshots so projections survive restarts.
 */
public interface PoolAvailabilitySnapshotRepository {

    List<PoolAvailabilityStatus> findAll();

    Optional<PoolAvailabilityStatus> findByPoolId(String poolId);

    void save(PoolAvailabilityStatus status);

    void saveAll(Collection<PoolAvailabilityStatus> statuses);
}
