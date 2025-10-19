package com.zero.pool.domain.application.service;

import com.zero.pool.domain.core.PoolDefinition;

import java.util.Optional;

public interface PoolDefinitionRepository {

    void save(PoolDefinition pool);

    Optional<PoolDefinition> findByPoolId(String poolId);
}
