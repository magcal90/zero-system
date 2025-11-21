package com.zero.common.domain.events.settlement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Event payload describing the settlement outcome for a single leg in a roll bet.
 */
public record LegSettledData(String workflowId,
                             String betId,
                             String ticketId,
                             String poolId,
                             String raceId,
                             int legNumber,
                             LegSettlementOutcome outcome,
                             BigDecimal carryForwardAmount,
                             BigDecimal payoutAmount,
                             BigDecimal refundAmount,
                             String currency,
                             boolean finalLeg,
                             Instant settledAt,
                             String remarks) {

    public LegSettledData {
        Objects.requireNonNull(workflowId, "workflowId");
        Objects.requireNonNull(betId, "betId");
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(outcome, "outcome");
        if (legNumber <= 0) {
            throw new IllegalArgumentException("legNumber must be positive");
        }
        if (carryForwardAmount != null && carryForwardAmount.signum() < 0) {
            throw new IllegalArgumentException("carryForwardAmount must be >= 0");
        }
        if (payoutAmount != null && payoutAmount.signum() < 0) {
            throw new IllegalArgumentException("payoutAmount must be >= 0");
        }
        if (refundAmount != null && refundAmount.signum() < 0) {
            throw new IllegalArgumentException("refundAmount must be >= 0");
        }
        if (currency != null && currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code when provided");
        }
        Objects.requireNonNull(settledAt, "settledAt");
    }
}
