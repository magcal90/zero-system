package com.zero.wallet.domain.core;

import java.io.Serial;
import java.math.BigDecimal;

public class WalletInsufficientFundsException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public WalletInsufficientFundsException(String walletId, BigDecimal balance, BigDecimal attemptedDebit) {
        super("Wallet %s has insufficient funds. Balance=%s, attempted debit=%s"
                .formatted(walletId, balance, attemptedDebit));
    }
}
