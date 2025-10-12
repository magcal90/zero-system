package com.zero.common.domain.events.settlement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Event payload emitted when a settlement batch completes.
 */
public record SettlementCompletedData(String settlementId,
                                      String poolId,
                                      BigDecimal totalPayout,
                                      Long totalBets,
                                      String status,
                                      Instant completedAt,
                                      String currency) {

    public SettlementCompletedData {
        Objects.requireNonNull(settlementId, "settlementId");
        Objects.requireNonNull(poolId, "poolId");
        if (totalPayout != null && totalPayout.signum() < 0) {
            throw new IllegalArgumentException("totalPayout must be >= 0 when provided");
        }
        if (currency != null && currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code when provided");
        }
    }
}
