package com.zero.dividend.domain.application.service;

import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.dividend.domain.core.DividendDeclaration;

import java.util.List;
import java.util.Optional;

/**
 * Persistence port for storing snapshots, intermediate race results, and declared dividends.
 */
public interface DividendRepository {

    void saveSnapshot(PoolSnapshotData snapshot);

    List<PoolSnapshotData> findSnapshotsByRaceId(String raceId);

    Optional<PoolSnapshotData> findSnapshotByPoolId(String poolId);

    void deleteSnapshot(String poolId);

    void savePendingResult(RaceResultPublishedData result);

    Optional<RaceResultPublishedData> findPendingResult(String raceId);

    void deletePendingResult(String raceId);

    void saveDividend(DividendDeclaration declaration);

    boolean hasDeclaredDividend(String poolId, String raceId);
}
