package com.zero.wallet.domain.application.service;

import java.math.BigDecimal;
import java.util.Objects;

public record RefundWalletCommand(
        String accountId,
        String walletId,
        BigDecimal amount,
        String referenceId,
        String reason,
        String currency,
        String correlationId) {

    public RefundWalletCommand {
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(walletId, "walletId");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currency, "currency");
    }
}
