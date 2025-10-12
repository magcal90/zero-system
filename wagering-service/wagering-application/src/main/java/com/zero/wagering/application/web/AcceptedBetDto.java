package com.zero.wagering.application.web;

import java.math.BigDecimal;
import java.time.Instant;

public record AcceptedBetDto(
        String betId,
        String poolId,
        BigDecimal totalStake,
        String status,
        Instant createdAt) {
}
