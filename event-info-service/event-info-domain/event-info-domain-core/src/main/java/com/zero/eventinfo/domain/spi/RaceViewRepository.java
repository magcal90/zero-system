package com.zero.eventinfo.domain.spi;

import com.zero.eventinfo.domain.model.RacePhase;
import com.zero.eventinfo.domain.model.RaceView;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence port for the Event Info read model.
 */
public interface RaceViewRepository {

    RaceView save(RaceView raceView);

    Optional<RaceView> findById(UUID raceId);

    Optional<RaceView> findByPoolId(UUID poolId);

    List<RaceView> findByMeeting(UUID meetingId);

    List<RaceView> findUpcoming(OffsetDateTime from, OffsetDateTime to);

    List<RaceView> findByPhase(RacePhase phase);
}
