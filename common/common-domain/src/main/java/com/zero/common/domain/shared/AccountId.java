package com.zero.common.domain.shared;

/**
 * Canonical account identifier.
 */
public record AccountId(String value) {

    public AccountId {
        value = IdentifierUtils.normalize(value, "accountId");
    }

    @Override
    @SuppressWarnings("NullableProblems")
    public String toString() {
        return value;
    }
}
