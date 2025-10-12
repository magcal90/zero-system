package com.zero.common.domain.accounts;

import java.time.Instant;
import java.util.Objects;

/**
 * Canonical account aggregate aligned with account.yaml.
 */
public final class Account {

    private final String accountId;
    private final String username;
    private final String walletId;
    private final AccountStatus status;
    private final Instant createdAt;

    public Account(String accountId, String username, String walletId, AccountStatus status, Instant createdAt) {
        this.accountId = Objects.requireNonNull(accountId, "accountId");
        this.username = Objects.requireNonNull(username, "username");
        this.walletId = Objects.requireNonNull(walletId, "walletId");
        this.status = Objects.requireNonNull(status, "status");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public String accountId() {
        return accountId;
    }

    public String username() {
        return username;
    }

    public String walletId() {
        return walletId;
    }

    public AccountStatus status() {
        return status;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
