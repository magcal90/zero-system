package com.zero.wallet.dataaccess;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "wallet_receivable",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_wallet_receivable_adjustment_identity",
                columnNames = {"wallet_id", "bet_id", "pool_id", "from_dividend_version", "to_dividend_version"}))
class ReceivableEntity {

    @Id
    private String receivableId;

    @Column(name = "account_id", nullable = false)
    private String accountId;

    @Column(name = "wallet_id", nullable = false)
    private String walletId;

    @Column(name = "original_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal originalAmount;

    @Column(name = "remaining_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal remainingAmount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "bet_id", nullable = false)
    private String betId;

    @Column(name = "race_id", nullable = false)
    private String raceId;

    @Column(name = "pool_id", nullable = false)
    private String poolId;

    @Column(name = "from_dividend_version", nullable = false)
    private int fromDividendVersion;

    @Column(name = "to_dividend_version", nullable = false)
    private int toDividendVersion;

    @Column(name = "adjustment_event_id", nullable = false)
    private String adjustmentEventId;

    @Column(nullable = false)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "settled_at")
    private Instant settledAt;

    protected ReceivableEntity() {
    }

    ReceivableEntity(String receivableId,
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
        this.receivableId = receivableId;
        this.accountId = accountId;
        this.walletId = walletId;
        this.originalAmount = originalAmount;
        this.remainingAmount = remainingAmount;
        this.currency = currency;
        this.betId = betId;
        this.raceId = raceId;
        this.poolId = poolId;
        this.fromDividendVersion = fromDividendVersion;
        this.toDividendVersion = toDividendVersion;
        this.adjustmentEventId = adjustmentEventId;
        this.status = status;
        this.createdAt = createdAt;
        this.settledAt = settledAt;
    }

    String getReceivableId() {
        return receivableId;
    }

    String getAccountId() {
        return accountId;
    }

    String getWalletId() {
        return walletId;
    }

    BigDecimal getOriginalAmount() {
        return originalAmount;
    }

    BigDecimal getRemainingAmount() {
        return remainingAmount;
    }

    String getCurrency() {
        return currency;
    }

    String getBetId() {
        return betId;
    }

    String getRaceId() {
        return raceId;
    }

    String getPoolId() {
        return poolId;
    }

    int getFromDividendVersion() {
        return fromDividendVersion;
    }

    int getToDividendVersion() {
        return toDividendVersion;
    }

    String getAdjustmentEventId() {
        return adjustmentEventId;
    }

    String getStatus() {
        return status;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    Instant getSettledAt() {
        return settledAt;
    }
}

