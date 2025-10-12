package com.zero.wallet.domain.core;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record WalletTransaction(
        String transactionId,
        String referenceId,
        WalletTransactionType type,
        BigDecimal amount,
        String reason,
        BigDecimal balanceAfter,
        Instant occurredAt) {

    public WalletTransaction {
        Objects.requireNonNull(transactionId, "transactionId");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(balanceAfter, "balanceAfter");
        Objects.requireNonNull(occurredAt, "occurredAt");
    }

    public static WalletTransaction debit(String referenceId,
                                          BigDecimal amount,
                                          String reason,
                                          BigDecimal balanceAfter) {
        return create(referenceId, amount, reason, balanceAfter, WalletTransactionType.DEBIT);
    }

    public static WalletTransaction credit(String referenceId,
                                           BigDecimal amount,
                                           String reason,
                                           BigDecimal balanceAfter) {
        return create(referenceId, amount, reason, balanceAfter, WalletTransactionType.CREDIT);
    }

    public static WalletTransaction refund(String referenceId,
                                           BigDecimal amount,
                                           String reason,
                                           BigDecimal balanceAfter) {
        return create(referenceId, amount, reason, balanceAfter, WalletTransactionType.REFUND);
    }

    public static WalletTransaction payout(String referenceId,
                                           BigDecimal amount,
                                           String reason,
                                           BigDecimal balanceAfter) {
        return create(referenceId, amount, reason, balanceAfter, WalletTransactionType.PAYOUT);
    }

    public static WalletTransaction adjustment(String referenceId,
                                               BigDecimal amount,
                                               String reason,
                                               BigDecimal balanceAfter) {
        return create(referenceId, amount, reason, balanceAfter, WalletTransactionType.ADJUSTMENT);
    }

    public static WalletTransaction restore(String transactionId,
                                            String referenceId,
                                            WalletTransactionType type,
                                            BigDecimal amount,
                                            String reason,
                                            BigDecimal balanceAfter,
                                            Instant occurredAt) {
        return new WalletTransaction(transactionId,
                referenceId,
                type,
                amount.setScale(2),
                reason,
                balanceAfter.setScale(2),
                occurredAt);
    }

    private static WalletTransaction create(String referenceId,
                                            BigDecimal amount,
                                            String reason,
                                            BigDecimal balanceAfter,
                                            WalletTransactionType type) {
        return new WalletTransaction(
                UUID.randomUUID().toString(),
                referenceId,
                type,
                amount.setScale(2),
                reason,
                balanceAfter.setScale(2),
                Instant.now());
    }
}
