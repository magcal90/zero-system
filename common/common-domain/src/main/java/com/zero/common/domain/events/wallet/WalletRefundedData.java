package com.zero.common.domain.events.wallet;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Event payload emitted when a refund is posted back to a wallet.
 */
public record WalletRefundedData(String walletId,
                                 String accountId,
                                 String transactionId,
                                 BigDecimal amount,
                                 BigDecimal balanceAfter,
                                 String currency,
                                 String referenceId,
                                 String reasonCode,
                                 Instant refundedAt) {

    public WalletRefundedData {
        if (amount != null && amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be greater than zero when provided");
        }
        if (currency != null && currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code when provided");
        }
    }
}
