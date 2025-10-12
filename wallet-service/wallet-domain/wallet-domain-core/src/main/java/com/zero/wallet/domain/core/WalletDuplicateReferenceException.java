package com.zero.wallet.domain.core;

public class WalletDuplicateReferenceException extends RuntimeException {

    public WalletDuplicateReferenceException(String walletId, String referenceId) {
        super("Wallet %s already processed reference %s".formatted(walletId, referenceId));
    }
}
