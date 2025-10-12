package com.zero.wallet.dataaccess;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "wallet")
class WalletEntity {

    @Id
    private String walletId;

    @Column(nullable = false)
    private String accountId;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    @OneToMany(mappedBy = "wallet", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<WalletTransactionEntity> transactions = new ArrayList<>();

    protected WalletEntity() {
    }

    WalletEntity(String walletId, String accountId, String currency, BigDecimal balance) {
        this.walletId = walletId;
        this.accountId = accountId;
        this.currency = currency;
        this.balance = balance;
    }

    String getWalletId() {
        return walletId;
    }

    String getAccountId() {
        return accountId;
    }

    String getCurrency() {
        return currency;
    }

    BigDecimal getBalance() {
        return balance;
    }

    List<WalletTransactionEntity> getTransactions() {
        return transactions;
    }

    void setBalance(BigDecimal balance) {
        this.balance = balance;
    }
}
