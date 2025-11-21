package com.zero.common.domain.shared;

/**
 * Identifier for tote pools.
 */
public record PoolId(String value) {

    public PoolId {
        value = IdentifierUtils.normalize(value, "poolId");
    }

    @Override
    public String toString() {
        return value;
    }
}
