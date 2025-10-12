package com.zero.common.domain.events.bets;

import com.zero.common.domain.BetSelection;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Payload emitted once a bet has passed validation and been accepted.
 */
public record BetPlacedData(String ticketId,
                            String betId,
                            String accountId,
                            String poolId,
                            BetSelection selection,
                            BigDecimal totalStake,
                            String currency,
                            String channel,
                            String status,
                            Instant placedAt) {

    public BetPlacedData {
        Objects.requireNonNull(betId, "betId");
        Objects.requireNonNull(poolId, "poolId");
        if (totalStake != null && totalStake.signum() <= 0) {
            throw new IllegalArgumentException("totalStake must be positive when provided");
        }
        if (currency != null && currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code when provided");
        }
    }
}
