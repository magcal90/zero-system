package com.zero.wagering.domain.core;

import com.zero.common.domain.bets.Bet;

import java.util.List;
import java.util.Objects;

/**
 * Result value object returned by the domain service after evaluating a ticket.
 */
public record BetPlacementResult(List<Bet> acceptedBets) {

    public BetPlacementResult {
        acceptedBets = List.copyOf(Objects.requireNonNull(acceptedBets, "acceptedBets"));
    }

    public static BetPlacementResult empty() {
        return new BetPlacementResult(List.of());
    }
}
