package com.zero.settlement.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface PendingCarryForwardPoolEventJpaRepository
        extends JpaRepository<PendingCarryForwardPoolEventEntity, PendingCarryForwardPoolEventId> {

    List<PendingCarryForwardPoolEventEntity> findByRaceId(String raceId);
}
