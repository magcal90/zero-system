package com.zero.wallet.domain.application.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public record HandleBetAdjustmentCommand(String adjustmentEventId,
                                         String correlationId,
                                         String accountId,
                                         String betId,
                                         String raceId,
                                         String poolId,
                                         int fromDividendVersion,
                                         int toDividendVersion,
                                         BigDecimal delta,
                                         String currency,
                                         String payoutChannel,
                                         String bettorFinality,
                                         Instant occurredAt) {

    public HandleBetAdjustmentCommand {
        Objects.requireNonNull(adjustmentEventId, "adjustmentEventId");
        Objects.requireNonNull(betId, "betId");
        Objects.requireNonNull(raceId, "raceId");
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(delta, "delta");
        Objects.requireNonNull(occurredAt, "occurredAt");
        if (fromDividendVersion < 1) {
            throw new IllegalArgumentException("fromDividendVersion must be >= 1");
        }
        if (toDividendVersion <= fromDividendVersion) {
            throw new IllegalArgumentException("toDividendVersion must be > fromDividendVersion");
        }
    }
}
