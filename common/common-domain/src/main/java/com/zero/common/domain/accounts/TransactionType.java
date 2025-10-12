package com.zero.common.domain.accounts;

/**
 * Ledger transaction classification derived from transaction.yaml.
 */
public enum TransactionType {
    DEBIT,
    CREDIT,
    REFUND,
    ADJUSTMENT
}
