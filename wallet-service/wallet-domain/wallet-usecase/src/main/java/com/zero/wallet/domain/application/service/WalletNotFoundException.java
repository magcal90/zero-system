package com.zero.wallet.domain.application.service;

import java.io.Serial;

public class WalletNotFoundException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public WalletNotFoundException(String walletId) {
        super("Wallet %s not found".formatted(walletId));
    }
}
