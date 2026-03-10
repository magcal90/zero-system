package com.zero.eventinfo.dataaccess.race.repository;

import com.zero.eventinfo.dataaccess.race.entity.RaceViewEntity;
import com.zero.eventinfo.domain.model.RacePhase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RaceViewJpaRepository extends JpaRepository<RaceViewEntity, UUID> {

    List<RaceViewEntity> findByMeetingId(UUID meetingId);

    List<RaceViewEntity> findByScheduledStartTimeBetween(OffsetDateTime from, OffsetDateTime to);

    List<RaceViewEntity> findByPhase(RacePhase phase);

    Optional<RaceViewEntity> findFirstByPoolsPoolId(UUID poolId);
}
