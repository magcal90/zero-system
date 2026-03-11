package com.zero.common.domain.events.wallet;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Event payload emitted when a receivable is reduced by an incoming credit allocation.
 */
public record ReceivableReducedData(String receivableId,
                                    String walletId,
                                    BigDecimal appliedAmount,
                                    BigDecimal remainingAmount,
                                    String transactionId,
                                    String allocationType,
                                    Instant occurredAt,
                                    String currency) {

    public ReceivableReducedData {
        Objects.requireNonNull(receivableId, "receivableId");
        Objects.requireNonNull(walletId, "walletId");
        Objects.requireNonNull(appliedAmount, "appliedAmount");
        Objects.requireNonNull(remainingAmount, "remainingAmount");
        Objects.requireNonNull(transactionId, "transactionId");
        Objects.requireNonNull(allocationType, "allocationType");
        Objects.requireNonNull(occurredAt, "occurredAt");
        if (appliedAmount.signum() <= 0) {
            throw new IllegalArgumentException("appliedAmount must be > 0");
        }
        if (remainingAmount.signum() < 0) {
            throw new IllegalArgumentException("remainingAmount must be >= 0");
        }
        if (currency != null && currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code when provided");
        }
    }
}

