package com.zero.eventinfo.application.query;

import com.zero.eventinfo.domain.model.RacePhase;
import com.zero.eventinfo.domain.model.RaceView;
import com.zero.eventinfo.domain.model.RaceViewNotFoundException;
import com.zero.eventinfo.domain.spi.RaceViewRepository;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class RaceQueryService {

    private final RaceViewRepository raceViewRepository;

    public RaceQueryService(RaceViewRepository raceViewRepository) {
        this.raceViewRepository = Objects.requireNonNull(raceViewRepository, "raceViewRepository must not be null");
    }

    public RaceView getRace(UUID raceId) {
        return raceViewRepository.findById(raceId)
                .orElseThrow(() -> new RaceViewNotFoundException(raceId));
    }

    public List<RaceView> getUpcoming(OffsetDateTime from, OffsetDateTime to) {
        return raceViewRepository.findUpcoming(from, to);
    }

    public List<RaceView> getByMeeting(UUID meetingId) {
        return raceViewRepository.findByMeeting(meetingId);
    }

    public List<RaceView> getByPhase(RacePhase phase) {
        return raceViewRepository.findByPhase(phase);
    }
}
