package com.zero.pool.domain.application.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

public record PoolOddsView(String poolId,
                           String raceId,
                           String poolType,
                           BigDecimal grossAmount,
                           BigDecimal netAmount,
                           String currency,
                           Map<Integer, BigDecimal> estimatedDividends,
                           Instant updatedAt) {
}
