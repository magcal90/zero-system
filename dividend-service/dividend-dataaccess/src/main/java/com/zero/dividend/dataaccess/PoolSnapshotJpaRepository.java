package com.zero.dividend.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface PoolSnapshotJpaRepository extends JpaRepository<PoolSnapshotEntity, String> {

    List<PoolSnapshotEntity> findByRaceId(String raceId);
}
