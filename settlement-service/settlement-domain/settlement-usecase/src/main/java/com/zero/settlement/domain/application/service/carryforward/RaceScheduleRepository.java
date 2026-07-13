package com.zero.settlement.domain.application.service.carryforward;

import java.time.Instant;
import java.util.List;

public interface RaceScheduleRepository {

    List<CarryForwardRaceCandidate> findCandidateRacesInMeeting(String sourceMeetingId,
                                                                Instant afterScheduledStartTime,
                                                                int afterRaceSequence,
                                                                String poolType);

    List<CarryForwardRaceCandidate> findCandidateRacesInZone(String zone,
                                                             Instant afterScheduledStartTime,
                                                             String sourceRaceId,
                                                             String poolType);
}
