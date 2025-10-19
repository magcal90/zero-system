package com.zero.event.dataaccess.race.mapper;

import com.zero.event.dataaccess.race.entity.RaceEntity;
import com.zero.event.dataaccess.race.entity.RacePoolEntity;
import com.zero.event.domain.model.Pool;
import com.zero.event.domain.model.PoolStatus;
import com.zero.event.domain.model.Race;
import com.zero.event.domain.model.RaceResult;
import com.zero.event.domain.model.RaceStatus;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RaceDataAccessMapper {

    public RaceEntity toEntity(Race race) {
        RaceEntity entity = new RaceEntity();
        entity.setRaceId(race.raceId());
        entity.setMeetingId(race.meetingId());
        entity.setRaceNumber(race.raceNumber());
        entity.setScheduledStartTime(race.scheduledStartTime());
        entity.setMeetingName(race.meetingName().orElse(null));
        entity.setVenue(race.venue().orElse(null));
        entity.setStatus(race.status().name());
        entity.setCreatedAt(race.createdAt());
        entity.setUpdatedAt(race.updatedAt());
        entity.setCancellationReason(race.cancellationReason().orElse(null));

        race.result().ifPresent(result -> {
            entity.setOfficialOutcome(result.officialOutcome());
            entity.setResultPublishedAt(result.publishedAt());
            entity.setResultSource(result.sourceSystem());
            entity.setResultRemarks(result.remarks());
        });

        if (race.result().isEmpty()) {
            entity.setOfficialOutcome(null);
            entity.setResultPublishedAt(null);
            entity.setResultSource(null);
            entity.setResultRemarks(null);
        }

        List<RacePoolEntity> poolEntities = race.pools().stream()
                .map(pool -> {
                    RacePoolEntity poolEntity = new RacePoolEntity();
                    poolEntity.setPoolId(pool.poolId());
                    poolEntity.setPoolCode(pool.poolCode());
                    poolEntity.setStatus(pool.status().name());
                    return poolEntity;
                })
                .toList();
        entity.setPools(poolEntities);
        return entity;
    }

    public Race toDomain(RaceEntity entity) {
        List<Pool> pools = entity.getPools().stream()
                .map(poolEntity -> Pool.restore(
                        poolEntity.getPoolId(),
                        poolEntity.getPoolCode(),
                        PoolStatus.valueOf(poolEntity.getStatus())))
                .toList();

        RaceResult result = null;
        if (entity.getOfficialOutcome() != null && entity.getResultPublishedAt() != null) {
            result = new RaceResult(
                    entity.getOfficialOutcome(),
                    entity.getResultPublishedAt(),
                    entity.getResultSource(),
                    entity.getResultRemarks()
            );
        }

        return Race.restore(
                entity.getRaceId(),
                entity.getMeetingId(),
                entity.getRaceNumber(),
                entity.getScheduledStartTime(),
                entity.getMeetingName(),
                entity.getVenue(),
                RaceStatus.valueOf(entity.getStatus()),
                pools,
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                result,
                entity.getCancellationReason()
        );
    }
}
