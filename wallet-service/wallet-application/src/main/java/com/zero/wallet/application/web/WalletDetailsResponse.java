package com.zero.wallet.application.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record WalletDetailsResponse(
        String walletId,
        String accountId,
        String currency,
        BigDecimal balance,
        List<WalletTransactionResponse> transactions) {

    public record WalletTransactionResponse(
            String transactionId,
            String type,
            BigDecimal amount,
            BigDecimal balanceAfter,
            String referenceId,
            String reason,
            Instant occurredAt) {
    }
}
