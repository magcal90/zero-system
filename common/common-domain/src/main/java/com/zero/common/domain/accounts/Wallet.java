package com.zero.common.domain.accounts;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Canonical wallet aggregate as defined by wallet.yaml.
 */
public final class Wallet {

    private final String walletId;
    private final BigDecimal balance;
    private final String currency;
    private final WalletStatus status;
    private final Instant updatedAt;

    public Wallet(String walletId,
                  BigDecimal balance,
                  String currency,
                  WalletStatus status,
                  Instant updatedAt) {
        this.walletId = Objects.requireNonNull(walletId, "walletId");
        this.balance = Objects.requireNonNull(balance, "balance");
        this.currency = Objects.requireNonNull(currency, "currency");
        this.status = Objects.requireNonNull(status, "status");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public String walletId() {
        return walletId;
    }

    public BigDecimal balance() {
        return balance;
    }

    public String currency() {
        return currency;
    }

    public WalletStatus status() {
        return status;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
