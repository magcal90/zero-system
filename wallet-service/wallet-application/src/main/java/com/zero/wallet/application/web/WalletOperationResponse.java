package com.zero.wallet.application.web;

import java.math.BigDecimal;

public record WalletOperationResponse(
        String walletId,
        BigDecimal balance,
        String correlationId) {
}
