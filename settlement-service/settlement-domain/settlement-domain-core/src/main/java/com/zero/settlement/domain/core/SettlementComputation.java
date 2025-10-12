package com.zero.settlement.domain.core;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * Aggregated outcome of settling all bets for a pool.
 */
public record SettlementComputation(List<BetSettlementOutcome> outcomes,
                                    BigDecimal totalPayout) {

    public SettlementComputation {
        outcomes = List.copyOf(Objects.requireNonNull(outcomes, "outcomes"));
        totalPayout = totalPayout == null ? BigDecimal.ZERO : totalPayout;
    }
}
