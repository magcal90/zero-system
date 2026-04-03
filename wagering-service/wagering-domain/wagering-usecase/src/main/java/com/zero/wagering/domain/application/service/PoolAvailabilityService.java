package com.zero.wagering.domain.application.service;

/**
 * Port used to verify if a pool is currently accepting bets.
 */
public interface PoolAvailabilityService {

    PoolAvailabilityStatus getAvailability(String poolId);

    static PoolAvailabilityService alwaysOpen() {
        return poolId -> PoolAvailabilityStatus.open(poolId, null, null);
    }
}
