package com.zero.common.domain.accounts;

/**
 * Lifecycle state of an account aggregate as described in account.yaml.
 */
public enum AccountStatus {
    ACTIVE,
    SUSPENDED,
    CLOSED
}
