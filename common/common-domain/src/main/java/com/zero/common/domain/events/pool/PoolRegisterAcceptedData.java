package com.zero.common.domain.events.pool;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Event payload emitted when a bet is accepted into a pool.
 */
public record PoolRegisterAcceptedData(String betId,
                                       String ticketId,
                                       String poolId,
                                       String poolType,
                                       String accountId,
                                       String currency,
                                       int selectionIndex,
                                       BigDecimal totalStake,
                                       BigDecimal grossPool,
                                       BigDecimal netPool,
                                       Instant registeredAt,
                                       List<SelectionStake> topSelections) {

    public PoolRegisterAcceptedData {
        Objects.requireNonNull(betId, "betId");
        Objects.requireNonNull(ticketId, "ticketId");
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(poolType, "poolType");
        Objects.requireNonNull(totalStake, "totalStake");
        Objects.requireNonNull(grossPool, "grossPool");
        Objects.requireNonNull(netPool, "netPool");
        Objects.requireNonNull(registeredAt, "registeredAt");
        topSelections = topSelections == null ? List.of() : List.copyOf(topSelections);
        if (selectionIndex < 0) {
            throw new IllegalArgumentException("selectionIndex must be non-negative");
        }
        if (currency != null && currency.length() != 3) {
            throw new IllegalArgumentException("currency must be 3-letter ISO code");
        }
    }

    public record SelectionStake(String selectionKey, BigDecimal totalStake) {
        public SelectionStake {
            Objects.requireNonNull(selectionKey, "selectionKey");
            Objects.requireNonNull(totalStake, "totalStake");
        }
    }
}
