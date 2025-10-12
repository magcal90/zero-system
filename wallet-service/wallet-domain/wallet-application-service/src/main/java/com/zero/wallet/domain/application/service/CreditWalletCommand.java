package com.zero.wallet.domain.application.service;

import java.math.BigDecimal;
import java.util.Objects;

public record CreditWalletCommand(
        String accountId,
        String walletId,
        BigDecimal amount,
        String referenceId,
        String reason,
        String currency,
        String correlationId) {

    public CreditWalletCommand {
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(walletId, "walletId");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currency, "currency");
    }
}
