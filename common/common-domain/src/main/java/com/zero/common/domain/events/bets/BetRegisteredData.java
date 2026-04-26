package com.zero.common.domain.events.bets;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Event payload emitted when a bet has been accepted into a tote pool.
 */
public record BetRegisteredData(String betId,
                                 String ticketId,
                                 String poolId,
                                 String accountId,
                                 BigDecimal stake,
                                 int selectionIndex,
                                 String selectionKey,
                                 BigDecimal poolTotal,
                                 BigDecimal selectionTotal,
                                 String currency,
                                 Instant registeredAt) {

    public BetRegisteredData {
        Objects.requireNonNull(betId, "betId");
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(poolTotal, "poolTotal");
        Objects.requireNonNull(selectionTotal, "selectionTotal");
        Objects.requireNonNull(registeredAt, "registeredAt");
        if (selectionIndex < 0) {
            throw new IllegalArgumentException("selectionIndex must be non-negative");
        }
        selectionKey = selectionKey == null || selectionKey.isBlank() ? null : selectionKey.trim().toUpperCase(java.util.Locale.ROOT);
    }

    public BetRegisteredData(String betId,
                             String ticketId,
                             String poolId,
                             String accountId,
                             BigDecimal stake,
                             int selectionIndex,
                             BigDecimal poolTotal,
                             BigDecimal selectionTotal,
                             String currency,
                             Instant registeredAt) {
        this(betId, ticketId, poolId, accountId, stake, selectionIndex, null, poolTotal, selectionTotal, currency, registeredAt);
    }
}
