package com.zero.event.domain.spi;

import com.zero.event.domain.model.Race;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence port for the Race aggregate.
 */
public interface RaceRepository {

    Race save(Race race);

    Optional<Race> findById(UUID raceId);

    boolean existsByMeetingAndNumber(UUID meetingId, int raceNumber);

    List<Race> findScheduledBetween(UUID meetingId, int fromRaceNumber, int toRaceNumber);
}
