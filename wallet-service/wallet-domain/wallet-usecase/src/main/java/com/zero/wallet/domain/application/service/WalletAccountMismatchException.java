package com.zero.wallet.domain.application.service;

public class WalletAccountMismatchException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public WalletAccountMismatchException(String walletId, String expectedAccountId, String actualAccountId) {
        super("Wallet %s belongs to account %s, but request referenced %s"
                .formatted(walletId, actualAccountId, expectedAccountId));
    }
}
