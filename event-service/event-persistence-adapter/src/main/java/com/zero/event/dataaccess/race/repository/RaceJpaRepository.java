package com.zero.event.dataaccess.race.repository;

import com.zero.event.dataaccess.race.entity.RaceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RaceJpaRepository extends JpaRepository<RaceEntity, UUID> {

    boolean existsByMeetingIdAndRaceNumber(UUID meetingId, int raceNumber);

    List<RaceEntity> findByMeetingIdAndRaceNumberBetween(UUID meetingId, int fromRaceNumber, int toRaceNumber);
}
