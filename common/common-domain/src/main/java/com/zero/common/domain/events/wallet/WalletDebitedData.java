package com.zero.common.domain.events.wallet;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Event payload emitted once a wallet debit has been persisted and outboxed.
 */
public record WalletDebitedData(String walletId,
                                String accountId,
                                String transactionId,
                                BigDecimal amount,
                                BigDecimal balanceAfter,
                                String currency,
                                String referenceId,
                                Instant debitedAt) {

    public WalletDebitedData {
        if (amount != null && amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be greater than zero when provided");
        }
        if (currency != null && currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code when provided");
        }
    }
}
