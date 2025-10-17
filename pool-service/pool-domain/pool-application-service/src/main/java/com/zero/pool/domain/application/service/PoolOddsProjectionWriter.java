package com.zero.pool.domain.application.service;

import java.util.Optional;

public interface PoolOddsProjectionWriter {

    void write(PoolOddsView view);

    Optional<PoolOddsView> find(String poolId);
}
