package com.zero.event.dataaccess.race.adapter;

import com.zero.event.dataaccess.race.entity.RaceEntity;
import com.zero.event.dataaccess.race.mapper.RaceDataAccessMapper;
import com.zero.event.dataaccess.race.repository.RaceJpaRepository;
import com.zero.event.domain.model.Race;
import com.zero.event.domain.spi.RaceRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class RaceRepositoryAdapter implements RaceRepository {

    private final RaceJpaRepository raceJpaRepository;
    private final RaceDataAccessMapper mapper;

    public RaceRepositoryAdapter(RaceJpaRepository raceJpaRepository,
                                 RaceDataAccessMapper mapper) {
        this.raceJpaRepository = raceJpaRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public Race save(Race race) {
        RaceEntity entity = mapper.toEntity(race);
        RaceEntity persisted = raceJpaRepository.save(entity);
        return mapper.toDomain(persisted);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Race> findById(UUID raceId) {
        return raceJpaRepository.findById(raceId)
                .map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByMeetingAndNumber(UUID meetingId, int raceNumber) {
        return raceJpaRepository.existsByMeetingIdAndRaceNumber(meetingId, raceNumber);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Race> findScheduledBetween(UUID meetingId, int fromRaceNumber, int toRaceNumber) {
        return raceJpaRepository.findByMeetingIdAndRaceNumberBetween(meetingId, fromRaceNumber, toRaceNumber)
                .stream()
                .map(mapper::toDomain)
                .toList();
    }
}
