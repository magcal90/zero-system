package com.zero.common.domain.events.bets;

import java.time.Instant;
import java.util.Objects;

/**
 * Event payload describing a bet cancellation.
 */
public record BetCancelledData(String ticketId,
                               String betId,
                               String accountId,
                               String poolId,
                               String reasonCode,
                               Instant cancelledAt) {

    public BetCancelledData {
        Objects.requireNonNull(betId, "betId");
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(reasonCode, "reasonCode");
    }
}
