package com.zero.wagering.application.web;

import com.zero.wagering.domain.application.service.PoolAvailabilityStatus;

import java.time.Instant;

public record PoolAvailabilityDto(String poolId,
                                  String raceId,
                                  boolean accepting,
                                  Instant closeAt) {

    static PoolAvailabilityDto from(PoolAvailabilityStatus status) {
        return new PoolAvailabilityDto(
                status.poolId(),
                status.raceId(),
                status.acceptingBets(),
                status.closeAt()
        );
    }
}
