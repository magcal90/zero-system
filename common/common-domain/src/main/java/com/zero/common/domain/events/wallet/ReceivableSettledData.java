package com.zero.common.domain.events.wallet;

import java.time.Instant;
import java.util.Objects;

/**
 * Event payload emitted when a receivable is fully settled.
 */
public record ReceivableSettledData(String receivableId,
                                    String walletId,
                                    Instant settledAt) {

    public ReceivableSettledData {
        Objects.requireNonNull(receivableId, "receivableId");
        Objects.requireNonNull(walletId, "walletId");
        Objects.requireNonNull(settledAt, "settledAt");
    }
}

