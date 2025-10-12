package com.zero.common.domain.accounts;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Immutable wallet transaction entry aligned with transaction.yaml.
 */
public final class Transaction {

    private final String transactionId;
    private final String walletId;
    private final TransactionType type;
    private final BigDecimal amount;
    private final BigDecimal balanceAfter;
    private final Instant occurredAt;
    private final String referenceId;

    public Transaction(String transactionId,
                       String walletId,
                       TransactionType type,
                       BigDecimal amount,
                       BigDecimal balanceAfter,
                       Instant occurredAt,
                       String referenceId) {
        this.transactionId = Objects.requireNonNull(transactionId, "transactionId");
        this.walletId = Objects.requireNonNull(walletId, "walletId");
        this.type = Objects.requireNonNull(type, "type");
        this.amount = Objects.requireNonNull(amount, "amount");
        this.balanceAfter = Objects.requireNonNull(balanceAfter, "balanceAfter");
        this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt");
        this.referenceId = referenceId;
    }

    public String transactionId() {
        return transactionId;
    }

    public String walletId() {
        return walletId;
    }

    public TransactionType type() {
        return type;
    }

    public BigDecimal amount() {
        return amount;
    }

    public BigDecimal balanceAfter() {
        return balanceAfter;
    }

    public Instant occurredAt() {
        return occurredAt;
    }

    public String referenceId() {
        return referenceId;
    }
}
