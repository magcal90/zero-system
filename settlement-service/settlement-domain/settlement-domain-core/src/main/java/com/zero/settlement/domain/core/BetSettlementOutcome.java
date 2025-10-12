package com.zero.settlement.domain.core;

import com.zero.common.domain.events.bets.BetSettlementStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Result of a single bet settlement operation.
 */
public record BetSettlementOutcome(String betId,
                                   BetSettlementStatus status,
                                   BigDecimal payout,
                                   BigDecimal refund,
                                   Instant settledAt) {

    public BetSettlementOutcome {
        Objects.requireNonNull(betId, "betId");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(settledAt, "settledAt");
        payout = payout == null ? BigDecimal.ZERO : payout;
        refund = refund == null ? BigDecimal.ZERO : refund;
        if (payout.signum() < 0 || refund.signum() < 0) {
            throw new IllegalArgumentException("payout/refund must be >= 0");
        }
    }
}
