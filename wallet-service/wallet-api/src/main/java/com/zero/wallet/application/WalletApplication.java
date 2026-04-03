package com.zero.wallet.application;

@Deprecated(since = "SB4-UP", forRemoval = false)
public class WalletApplication {

    public static void main(String[] args) {
        throw new IllegalStateException("Use wallet-service/wallet-boot module entrypoint instead of wallet-api.");
    }
}
