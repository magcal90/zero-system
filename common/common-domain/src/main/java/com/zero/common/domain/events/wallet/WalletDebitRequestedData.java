package com.zero.common.domain.events.wallet;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Event payload requesting the wallet service to perform a debit operation.
 */
public record WalletDebitRequestedData(String requestId,
                                       String walletId,
                                       String accountId,
                                       BigDecimal amount,
                                       String currency,
                                       String referenceId,
                                       String reason,
                                       Instant requestedAt,
                                       String correlationId) {

    public WalletDebitRequestedData {
        Objects.requireNonNull(requestId, "requestId");
        Objects.requireNonNull(walletId, "walletId");
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(referenceId, "referenceId");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(requestedAt, "requestedAt");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        if (currency != null && currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code when provided");
        }
    }
}
