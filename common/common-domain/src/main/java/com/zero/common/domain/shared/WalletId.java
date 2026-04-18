package com.zero.common.domain.shared;

/**
 * Identifier for wallet aggregates.
 */
public record WalletId(String value) {

    public WalletId {
        value = IdentifierUtils.normalize(value, "walletId");
    }

    @Override
    @SuppressWarnings("NullableProblems")
    public String toString() {
        return value;
    }
}
