package com.zero.pool.domain.application.service;

import com.zero.pool.domain.core.PoolDefinition;

import java.util.List;
import java.util.Optional;

public interface PoolDefinitionRepository {

    void save(PoolDefinition pool);

    Optional<PoolDefinition> findByPoolId(String poolId);

    List<PoolDefinition> findByRaceId(String raceId);
}
