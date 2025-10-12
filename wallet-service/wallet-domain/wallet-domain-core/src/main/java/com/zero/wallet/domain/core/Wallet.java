package com.zero.wallet.domain.core;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Wallet aggregate capturing balance and immutable transaction history.
 */
public final class Wallet {

    private final String walletId;
    private final String accountId;
    private final String currency;
    private final BigDecimal balance;
    private final List<WalletTransaction> transactions;

    private Wallet(String walletId,
                   String accountId,
                   String currency,
                   BigDecimal balance,
                   List<WalletTransaction> transactions) {
        this.walletId = Objects.requireNonNull(walletId, "walletId");
        this.accountId = Objects.requireNonNull(accountId, "accountId");
        this.currency = Objects.requireNonNull(currency, "currency");
        this.balance = balance.setScale(2);
        this.transactions = List.copyOf(transactions);
    }

    public static Wallet createNew(String walletId, String accountId, String currency) {
        return new Wallet(walletId, accountId, currency, BigDecimal.ZERO, List.of());
    }

    public static Wallet restore(String walletId,
                                 String accountId,
                                 String currency,
                                 BigDecimal balance,
                                 List<WalletTransaction> transactions) {
        return new Wallet(walletId, accountId, currency, balance, transactions);
    }

    public Wallet debit(BigDecimal amount,
                        String referenceId,
                        String reason) {
        validateAmount(amount);
        ensureReferenceNotUsed(referenceId);
        BigDecimal newBalance = balance.subtract(amount);
        if (newBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new WalletInsufficientFundsException(walletId, balance, amount);
        }
        WalletTransaction txn = WalletTransaction.debit(referenceId, amount, reason, newBalance);
        return appendTransaction(newBalance, txn);
    }

    public Wallet credit(BigDecimal amount,
                         String referenceId,
                         String reason) {
        return applyCredit(amount, referenceId, reason, WalletTransactionType.CREDIT);
    }

    public Wallet refund(BigDecimal amount,
                         String referenceId,
                         String reason) {
        return applyCredit(amount, referenceId, reason, WalletTransactionType.REFUND);
    }

    public Wallet payout(BigDecimal amount,
                         String referenceId,
                         String reason) {
        return applyCredit(amount, referenceId, reason, WalletTransactionType.PAYOUT);
    }

    public Wallet adjustment(BigDecimal amount,
                             String referenceId,
                             String reason) {
        return applyCredit(amount, referenceId, reason, WalletTransactionType.ADJUSTMENT);
    }

    public Optional<WalletTransaction> findTransaction(String referenceId) {
        return transactions.stream()
                .filter(txn -> txn.referenceId().equals(referenceId))
                .findFirst();
    }

    private void validateAmount(BigDecimal amount) {
        Objects.requireNonNull(amount, "amount");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be > 0");
        }
    }

    private void ensureReferenceNotUsed(String referenceId) {
        if (referenceId != null && findTransaction(referenceId).isPresent()) {
            throw new WalletDuplicateReferenceException(walletId, referenceId);
        }
    }

    private Wallet appendTransaction(BigDecimal newBalance, WalletTransaction transaction) {
        List<WalletTransaction> txns = new ArrayList<>(transactions);
        txns.add(transaction);
        return new Wallet(walletId, accountId, currency, newBalance, txns);
    }

    private Wallet applyCredit(BigDecimal amount,
                               String referenceId,
                               String reason,
                               WalletTransactionType type) {
        validateAmount(amount);
        ensureReferenceNotUsed(referenceId);
        BigDecimal newBalance = balance.add(amount);
        WalletTransaction txn = switch (type) {
            case CREDIT -> WalletTransaction.credit(referenceId, amount, reason, newBalance);
            case REFUND -> WalletTransaction.refund(referenceId, amount, reason, newBalance);
            case PAYOUT -> WalletTransaction.payout(referenceId, amount, reason, newBalance);
            case ADJUSTMENT -> WalletTransaction.adjustment(referenceId, amount, reason, newBalance);
            default -> throw new IllegalArgumentException("Unsupported credit transaction type: " + type);
        };
        return appendTransaction(newBalance, txn);
    }

    public String walletId() {
        return walletId;
    }

    public String accountId() {
        return accountId;
    }

    public String currency() {
        return currency;
    }

    public BigDecimal balance() {
        return balance;
    }

    public List<WalletTransaction> transactions() {
        return Collections.unmodifiableList(transactions);
    }
}
