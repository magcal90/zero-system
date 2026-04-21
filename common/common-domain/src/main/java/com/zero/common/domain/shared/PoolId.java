package com.zero.common.domain.shared;

/**
 * Identifier for tote pools.
 */
public record PoolId(String value) {

    public PoolId {
        value = IdentifierUtils.normalize(value, "poolId");
    }

    @Override
    @SuppressWarnings("NullableProblems")
    public String toString() {
        return value;
    }
}
