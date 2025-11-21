package com.zero.pool.domain.application.service;

import java.time.Instant;
import java.util.List;

public interface PoolReconciliationViewRepository {

    List<PoolReconciliationView> findByRaceId(String raceId);

    void purgeExpired(Instant now);
}
