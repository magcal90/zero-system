package com.zero.pool.domain.core;

/**
 * Lifecycle states for the pool aggregate.
 */
public enum PoolStatus {
    DRAFT,
    ACTIVE,
    LOCKED,
    RESULTED,
    CANCELLED
}
