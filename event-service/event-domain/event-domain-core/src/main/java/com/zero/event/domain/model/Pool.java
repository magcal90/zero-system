package com.zero.event.domain.model;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Aggregate component capturing the state of a betting pool tied to a race.
 */
public final class Pool {

    private final UUID poolId;
    private final String poolCode;
    private PoolStatus status;

    private Pool(UUID poolId, String poolCode, PoolStatus status) {
        this.poolId = Objects.requireNonNull(poolId, "poolId must not be null");
        this.poolCode = validatePoolCode(poolCode);
        this.status = Objects.requireNonNull(status, "status must not be null");
    }

    public static Pool draft(UUID poolId, String poolCode) {
        return new Pool(poolId, poolCode, PoolStatus.DRAFT);
    }

    public static Pool restore(UUID poolId, String poolCode, PoolStatus status) {
        return new Pool(poolId, poolCode, status);
    }

    public UUID poolId() {
        return poolId;
    }

    public String poolCode() {
        return poolCode;
    }

    public PoolStatus status() {
        return status;
    }

    public boolean isDraft() {
        return status == PoolStatus.DRAFT;
    }

    public boolean isLocked() {
        return status == PoolStatus.LOCKED;
    }

    public boolean isActive() {
        return status == PoolStatus.ACTIVE;
    }

    public void activate() {
        ensureState(PoolStatus.DRAFT, "activate");
        status = PoolStatus.ACTIVE;
    }

    public void lock() {
        if (status == PoolStatus.LOCKED) {
            return;
        }
        ensureState(PoolStatus.ACTIVE, "lock");
        status = PoolStatus.LOCKED;
    }

    public void voidPool() {
        if (status == PoolStatus.VOID) {
            return;
        }
        status = PoolStatus.VOID;
    }

    private void ensureState(PoolStatus expected, String action) {
        if (status != expected) {
            throw new PoolLifecycleException(
                    "Pool %s cannot %s from %s state".formatted(poolId, action, status));
        }
    }

    private static String validatePoolCode(String poolCode) {
        Objects.requireNonNull(poolCode, "poolCode must not be null");
        String trimmed = poolCode.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("poolCode must not be blank");
        }
        return trimmed.toUpperCase(Locale.ROOT);
    }
}
