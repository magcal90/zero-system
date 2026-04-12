package com.zero.wallet.domain.application.service;

public class WalletNotFoundException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public WalletNotFoundException(String walletId) {
        super("Wallet %s not found".formatted(walletId));
    }
}
