package com.zero.common.domain.events.settlement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Event payload emitted when settlement computes a per-bet payout delta after rectification.
 */
public record BetAdjustmentComputedData(String betId,
                                        String ticketId,
                                        String accountId,
                                        String raceId,
                                        String poolId,
                                        int fromDividendVersion,
                                        int toDividendVersion,
                                        BigDecimal oldPayout,
                                        BigDecimal newPayout,
                                        BigDecimal delta,
                                        BetAdjustmentReason reason,
                                        Instant occurredAt,
                                        String currency,
                                        String payoutChannel,
                                        String bettorFinality) {

    public BetAdjustmentComputedData {
        Objects.requireNonNull(betId, "betId");
        Objects.requireNonNull(raceId, "raceId");
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(oldPayout, "oldPayout");
        Objects.requireNonNull(newPayout, "newPayout");
        Objects.requireNonNull(delta, "delta");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(occurredAt, "occurredAt");
        if (fromDividendVersion < 1) {
            throw new IllegalArgumentException("fromDividendVersion must be >= 1");
        }
        if (toDividendVersion < 1) {
            throw new IllegalArgumentException("toDividendVersion must be >= 1");
        }
        if (toDividendVersion <= fromDividendVersion) {
            throw new IllegalArgumentException("toDividendVersion must be > fromDividendVersion");
        }
        if (currency != null && currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code when provided");
        }
    }
}
