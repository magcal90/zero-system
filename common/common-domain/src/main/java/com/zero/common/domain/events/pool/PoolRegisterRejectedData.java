package com.zero.common.domain.events.pool;

import java.time.Instant;
import java.util.Objects;

/**
 * Event payload emitted when a bet registration is rejected by the pool service.
 */
public record PoolRegisterRejectedData(String betId,
                                       String ticketId,
                                       String poolId,
                                       String reason,
                                       String description,
                                       Instant rejectedAt) {

    public PoolRegisterRejectedData {
        Objects.requireNonNull(betId, "betId");
        Objects.requireNonNull(ticketId, "ticketId");
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(rejectedAt, "rejectedAt");
    }
}
