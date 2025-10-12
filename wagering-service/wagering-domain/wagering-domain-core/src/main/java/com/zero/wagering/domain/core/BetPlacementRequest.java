package com.zero.wagering.domain.core;

import java.util.List;
import java.util.Objects;

/**
 * Aggregate request representing a bettor's ticket to be evaluated by the wagering domain.
 */
public record BetPlacementRequest(
        String ticketId,
        String requestId,
        String correlationId,
        String accountId,
        String channel,
        String currency,
        List<BetDescriptor> bets) {

    public BetPlacementRequest {
        Objects.requireNonNull(ticketId, "ticketId");
        if (accountId == null || accountId.isBlank()) {
            throw new IllegalArgumentException("accountId must not be blank");
        }
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(currency, "currency");
        bets = List.copyOf(Objects.requireNonNull(bets, "bets"));
        if (bets.isEmpty()) {
            throw new IllegalArgumentException("bets must contain at least one entry");
        }
    }
}
