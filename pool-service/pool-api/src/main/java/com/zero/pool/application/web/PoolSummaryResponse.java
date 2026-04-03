package com.zero.pool.application.web;

import com.zero.pool.domain.core.PoolDefinition;
import com.zero.pool.domain.core.PoolStatus;

import java.math.BigDecimal;
import java.time.Instant;

record PoolSummaryResponse(String poolId,
                           String raceId,
                           String poolType,
                           PoolStatus status,
                           BigDecimal commissionRate,
                           BigDecimal minimumStake,
                           String currency,
                           Instant createdAt,
                           Instant updatedAt) {

    static PoolSummaryResponse from(PoolDefinition definition) {
        return new PoolSummaryResponse(
                definition.poolId(),
                definition.raceId(),
                definition.poolType().name(),
                definition.status(),
                definition.commissionRate(),
                definition.minimumStake(),
                definition.currency(),
                definition.createdAt(),
                definition.updatedAt()
        );
    }
}
