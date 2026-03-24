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
        if (channel == null || channel.isBlank()) {
            throw new IllegalArgumentException("channel must not be blank");
        }
        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("currency must not be blank");
        }
        bets = List.copyOf(Objects.requireNonNull(bets, "bets"));
        if (bets.isEmpty()) {
            throw new IllegalArgumentException("bets must contain at least one entry");
        }
    }
}
