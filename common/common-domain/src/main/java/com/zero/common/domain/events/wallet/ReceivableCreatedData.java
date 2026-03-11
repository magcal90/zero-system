package com.zero.common.domain.events.wallet;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Event payload emitted when a receivable is created for rectification recovery.
 */
public record ReceivableCreatedData(String receivableId,
                                    String accountId,
                                    String walletId,
                                    BigDecimal amount,
                                    String currency,
                                    String betId,
                                    String raceId,
                                    String poolId,
                                    int fromDividendVersion,
                                    int toDividendVersion,
                                    String adjustmentEventId,
                                    String status,
                                    Instant occurredAt) {

    public ReceivableCreatedData {
        Objects.requireNonNull(receivableId, "receivableId");
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(walletId, "walletId");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(betId, "betId");
        Objects.requireNonNull(raceId, "raceId");
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(adjustmentEventId, "adjustmentEventId");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(occurredAt, "occurredAt");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be > 0");
        }
        if (currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code");
        }
        if (fromDividendVersion < 1) {
            throw new IllegalArgumentException("fromDividendVersion must be >= 1");
        }
        if (toDividendVersion <= fromDividendVersion) {
            throw new IllegalArgumentException("toDividendVersion must be > fromDividendVersion");
        }
    }
}

