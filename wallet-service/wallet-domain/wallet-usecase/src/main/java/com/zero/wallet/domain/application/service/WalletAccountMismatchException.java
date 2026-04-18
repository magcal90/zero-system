package com.zero.wallet.domain.application.service;

import java.io.Serial;

public class WalletAccountMismatchException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public WalletAccountMismatchException(String walletId, String expectedAccountId, String actualAccountId) {
        super("Wallet %s belongs to account %s, but request referenced %s"
                .formatted(walletId, actualAccountId, expectedAccountId));
    }
}
