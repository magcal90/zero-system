package com.zero.wallet.domain.application.service;

public class WalletNotFoundException extends RuntimeException {

    public WalletNotFoundException(String walletId) {
        super("Wallet %s not found".formatted(walletId));
    }
}
