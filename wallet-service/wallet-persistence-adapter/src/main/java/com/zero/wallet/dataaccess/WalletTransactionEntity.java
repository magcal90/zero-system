package com.zero.wallet.dataaccess;

import com.zero.wallet.domain.core.WalletTransactionType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "wallet_transaction",
        uniqueConstraints = @UniqueConstraint(name = "uk_wallet_reference", columnNames = {"wallet_id", "reference_id"}))
class WalletTransactionEntity {

    @Id
    private String transactionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wallet_id")
    private WalletEntity wallet;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private WalletTransactionType type;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balanceAfter;

    @Column(length = 128)
    private String referenceId;

    @Column(length = 256)
    private String reason;

    @Column(nullable = false)
    private Instant occurredAt;

    protected WalletTransactionEntity() {
    }

    WalletTransactionEntity(String transactionId,
                            WalletEntity wallet,
                            WalletTransactionType type,
                            BigDecimal amount,
                            BigDecimal balanceAfter,
                            String referenceId,
                            String reason,
                            Instant occurredAt) {
        this.transactionId = transactionId;
        this.wallet = wallet;
        this.type = type;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.referenceId = referenceId;
        this.reason = reason;
        this.occurredAt = occurredAt;
    }

    String getTransactionId() {
        return transactionId;
    }

    WalletTransactionType getType() {
        return type;
    }

    BigDecimal getAmount() {
        return amount;
    }

    BigDecimal getBalanceAfter() {
        return balanceAfter;
    }

    String getReferenceId() {
        return referenceId;
    }

    String getReason() {
        return reason;
    }

    Instant getOccurredAt() {
        return occurredAt;
    }
}
