package com.zero.pool.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

interface PoolOddsProjectionJpaRepository extends JpaRepository<PoolOddsProjectionEntity, String> {

    List<PoolOddsProjectionEntity> findByRaceId(String raceId);

    List<PoolOddsProjectionEntity> findByRaceIdAndExpiresAtAfter(String raceId, Instant threshold);

    void deleteByExpiresAtBefore(Instant threshold);
}
