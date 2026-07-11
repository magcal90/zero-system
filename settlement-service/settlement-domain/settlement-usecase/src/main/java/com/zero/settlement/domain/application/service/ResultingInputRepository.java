package com.zero.settlement.domain.application.service;

import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.race.RaceResultPublishedData;

import java.util.List;
import java.util.Optional;

public interface ResultingInputRepository {

    void saveSnapshot(PoolSnapshotData snapshot);

    void saveRaceResult(RaceResultPublishedData result);

    Optional<RaceResultPublishedData> findRaceResult(String raceId);

    List<PoolSnapshotData> findSnapshotsByRaceId(String raceId);

    boolean hasDeclaredDividend(String poolId, String raceId);

    void markDividendDeclared(String poolId, String raceId);
}
