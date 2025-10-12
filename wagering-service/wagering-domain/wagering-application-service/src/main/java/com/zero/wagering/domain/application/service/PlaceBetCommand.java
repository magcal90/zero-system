package com.zero.wagering.domain.application.service;

import java.util.List;
import java.util.Objects;

/**
 * Application-layer command capturing the incoming ticket request.
 */
public record PlaceBetCommand(
        String ticketId,
        String requestId,
        String correlationId,
        String accountId,
        String channel,
        String currency,
        List<BetEntryCommand> bets) {

    public PlaceBetCommand {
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
