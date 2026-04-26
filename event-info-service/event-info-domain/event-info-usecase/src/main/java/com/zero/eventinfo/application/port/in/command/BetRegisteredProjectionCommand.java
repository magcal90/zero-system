package com.zero.eventinfo.application.port.in.command;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record BetRegisteredProjectionCommand(UUID poolId,
                                             long poolTotalCents,
                                             String selectionKey,
                                             long selectionTotalCents,
                                             Instant occurredAt) {
    public BetRegisteredProjectionCommand {
        Objects.requireNonNull(poolId, "poolId must not be null");
        if (poolTotalCents < 0) {
            throw new IllegalArgumentException("poolTotalCents must be non-negative");
        }
        if (selectionTotalCents < 0) {
            throw new IllegalArgumentException("selectionTotalCents must be non-negative");
        }
        selectionKey = selectionKey == null || selectionKey.isBlank() ? null : selectionKey.trim().toUpperCase(java.util.Locale.ROOT);
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }

    public BetRegisteredProjectionCommand(UUID poolId,
                                          long poolTotalCents,
                                          Instant occurredAt) {
        this(poolId, poolTotalCents, null, 0L, occurredAt);
    }
}
