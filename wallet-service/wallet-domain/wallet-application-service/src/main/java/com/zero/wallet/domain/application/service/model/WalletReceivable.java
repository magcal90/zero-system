package com.zero.wallet.domain.application.service.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public record WalletReceivable(String receivableId,
                               String accountId,
                               String walletId,
                               BigDecimal originalAmount,
                               BigDecimal remainingAmount,
                               String currency,
                               String betId,
                               String raceId,
                               String poolId,
                               int fromDividendVersion,
                               int toDividendVersion,
                               String adjustmentEventId,
                               String status,
                               Instant createdAt,
                               Instant settledAt) {

    public WalletReceivable {
        Objects.requireNonNull(receivableId, "receivableId");
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(walletId, "walletId");
        Objects.requireNonNull(originalAmount, "originalAmount");
        Objects.requireNonNull(remainingAmount, "remainingAmount");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(betId, "betId");
        Objects.requireNonNull(raceId, "raceId");
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(adjustmentEventId, "adjustmentEventId");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    public WalletReceivable reduce(BigDecimal applied, Instant occurredAt) {
        BigDecimal next = remainingAmount.subtract(applied);
        if (next.signum() < 0) {
            throw new IllegalArgumentException("applied amount exceeds remaining amount");
        }
        boolean settled = next.signum() == 0;
        return new WalletReceivable(
                receivableId,
                accountId,
                walletId,
                originalAmount,
                next,
                currency,
                betId,
                raceId,
                poolId,
                fromDividendVersion,
                toDividendVersion,
                adjustmentEventId,
                settled ? "SETTLED" : "ACTIVE",
                createdAt,
                settled ? occurredAt : settledAt
        );
    }

    public boolean isActive() {
        return "ACTIVE".equals(status) && remainingAmount.signum() > 0;
    }
}

