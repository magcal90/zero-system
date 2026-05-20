package com.zero.settlement.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface ResultingPoolSnapshotJpaRepository extends JpaRepository<ResultingPoolSnapshotEntity, String> {

    List<ResultingPoolSnapshotEntity> findByRaceIdOrderByPoolIdAsc(String raceId);
}
