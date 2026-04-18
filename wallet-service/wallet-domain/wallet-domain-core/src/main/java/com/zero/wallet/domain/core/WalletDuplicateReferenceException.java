package com.zero.wallet.domain.core;

import java.io.Serial;

public class WalletDuplicateReferenceException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public WalletDuplicateReferenceException(String walletId, String referenceId) {
        super("Wallet %s already processed reference %s".formatted(walletId, referenceId));
    }
}
