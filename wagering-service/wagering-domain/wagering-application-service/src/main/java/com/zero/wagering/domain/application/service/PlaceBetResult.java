package com.zero.wagering.domain.application.service;

import com.zero.common.domain.bets.Bet;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Result returned to the caller after a ticket has been processed.
 */
public record PlaceBetResult(
        String ticketId,
        String correlationId,
        Instant acceptedAt,
        TicketStatus status,
        int acceptedCount,
        int rejectedCount,
        List<Bet> acceptedBets) {

    public PlaceBetResult {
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
