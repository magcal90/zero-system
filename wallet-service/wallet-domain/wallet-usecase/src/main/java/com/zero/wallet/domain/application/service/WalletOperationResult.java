package com.zero.wallet.domain.application.service;

import java.math.BigDecimal;

public record WalletOperationResult(
        String walletId,
        BigDecimal balance,
        String correlationId) {
}
