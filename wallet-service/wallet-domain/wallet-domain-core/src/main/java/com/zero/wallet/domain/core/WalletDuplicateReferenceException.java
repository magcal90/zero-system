package com.zero.wallet.domain.core;

public class WalletDuplicateReferenceException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public WalletDuplicateReferenceException(String walletId, String referenceId) {
        super("Wallet %s already processed reference %s".formatted(walletId, referenceId));
    }
}
