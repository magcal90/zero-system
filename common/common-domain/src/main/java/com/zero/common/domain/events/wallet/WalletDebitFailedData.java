package com.zero.common.domain.events.wallet;

import java.math.BigDecimal;

/**
 * Payload emitted when a wallet debit operation fails.
 */
public record WalletDebitFailedData(String walletId,
                                    BigDecimal amount,
                                    String referenceId,
                                    String reason) {

    public WalletDebitFailedData {
        if (walletId == null || walletId.isBlank()) {
            throw new IllegalArgumentException("walletId must not be blank");
        }
        if (amount != null && amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be greater than zero when provided");
        }
        if (referenceId == null || referenceId.isBlank()) {
            throw new IllegalArgumentException("referenceId must not be blank");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("reason must not be blank");
        }
    }
}
