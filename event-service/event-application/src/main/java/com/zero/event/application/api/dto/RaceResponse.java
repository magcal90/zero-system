package com.zero.event.application.api.dto;

import com.zero.event.domain.model.Pool;
import com.zero.event.domain.model.Race;
import com.zero.event.domain.model.RaceResult;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record RaceResponse(
        UUID raceId,
        UUID meetingId,
        int raceNumber,
        String status,
        OffsetDateTime scheduledStartTime,
        String meetingName,
        String venue,
        Instant createdAt,
        Instant updatedAt,
        String cancellationReason,
        RaceResultResponse result,
        List<PoolResponse> pools) {

    public static RaceResponse from(Race race) {
        return new RaceResponse(
                race.raceId(),
                race.meetingId(),
                race.raceNumber(),
                race.status().name(),
                race.scheduledStartTime(),
                race.meetingName().orElse(null),
                race.venue().orElse(null),
                race.createdAt(),
                race.updatedAt(),
                race.cancellationReason().orElse(null),
                race.result().map(RaceResultResponse::from).orElse(null),
                race.pools().stream().map(PoolResponse::from).toList()
        );
    }

    public record RaceResultResponse(String officialOutcome,
                                     Instant publishedAt,
                                     String sourceSystem,
                                     String remarks) {
        static RaceResultResponse from(RaceResult result) {
            return new RaceResultResponse(
                    result.officialOutcome(),
                    result.publishedAt(),
                    result.sourceSystem(),
                    result.remarks()
            );
        }
    }

    public record PoolResponse(UUID poolId,
                               String poolCode,
                               String status) {
        static PoolResponse from(Pool pool) {
            return new PoolResponse(pool.poolId(), pool.poolCode(), pool.status().name());
        }
    }
}
