package com.zero.wagering.domain.application.service;

import com.zero.common.domain.bets.Bet;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Persistence-friendly representation of an accepted ticket.
 */
public record WageringTicket(
        String ticketId,
        String requestId,
        String correlationId,
        String accountId,
        String channel,
        String currency,
        Instant createdAt,
        TicketStatus status,
        int acceptedCount,
        int rejectedCount,
        List<Bet> acceptedBets) {

    public WageringTicket {
        Objects.requireNonNull(ticketId, "ticketId");
        if (accountId == null || accountId.isBlank()) {
            throw new IllegalArgumentException("accountId must not be blank");
        }
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(status, "status");
        if (acceptedCount < 0) {
            throw new IllegalArgumentException("acceptedCount must be >= 0");
        }
        if (rejectedCount < 0) {
            throw new IllegalArgumentException("rejectedCount must be >= 0");
        }
        acceptedBets = List.copyOf(Objects.requireNonNull(acceptedBets, "acceptedBets"));
    }
}
