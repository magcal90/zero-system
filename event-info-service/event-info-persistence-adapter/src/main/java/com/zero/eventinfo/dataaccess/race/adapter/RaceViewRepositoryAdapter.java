package com.zero.eventinfo.dataaccess.race.adapter;

import com.zero.eventinfo.dataaccess.race.entity.RaceViewEntity;
import com.zero.eventinfo.dataaccess.race.mapper.RaceViewDataAccessMapper;
import com.zero.eventinfo.dataaccess.race.repository.RaceViewJpaRepository;
import com.zero.eventinfo.domain.model.RacePhase;
import com.zero.eventinfo.domain.model.RaceView;
import com.zero.eventinfo.domain.spi.RaceViewRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class RaceViewRepositoryAdapter implements RaceViewRepository {

    private final RaceViewJpaRepository jpaRepository;
    private final RaceViewDataAccessMapper mapper;

    public RaceViewRepositoryAdapter(RaceViewJpaRepository jpaRepository,
                                     RaceViewDataAccessMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public RaceView save(RaceView raceView) {
        RaceViewEntity entity = mapper.toEntity(raceView);
        RaceViewEntity persisted = jpaRepository.save(entity);
        return mapper.toDomain(persisted);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RaceView> findById(UUID raceId) {
        return jpaRepository.findById(raceId).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RaceView> findByPoolId(UUID poolId) {
        return jpaRepository.findFirstByPoolsPoolId(poolId).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RaceView> findByMeeting(UUID meetingId) {
        return jpaRepository.findByMeetingId(meetingId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RaceView> findUpcoming(OffsetDateTime from, OffsetDateTime to) {
        return jpaRepository.findByScheduledStartTimeBetween(from, to).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RaceView> findByPhase(RacePhase phase) {
        return jpaRepository.findByPhase(phase).stream()
                .map(mapper::toDomain)
                .toList();
    }
}
