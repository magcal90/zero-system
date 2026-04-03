package com.zero.pool.domain.application.service;

import com.zero.pool.domain.core.PoolLedger;

import java.util.Optional;

public interface PoolRepository {

    Optional<PoolLedger> findByPoolId(String poolId);

    void save(PoolLedger ledger);
}
