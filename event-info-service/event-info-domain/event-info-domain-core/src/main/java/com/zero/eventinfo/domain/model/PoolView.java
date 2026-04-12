package com.zero.eventinfo.domain.model;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Projection of a pool's dynamic totals used for UI odds and payout displays.
 */
public final class PoolView {

    private final UUID poolId;
    private final String poolCode;
    private long totalStakeCents;
    private Instant totalsUpdatedAt;
    private long declaredDividendCents;
    private Instant declaredDividendAt;
    private long settledPayoutCents;
    private Instant settlementUpdatedAt;

    private PoolView(UUID poolId, String poolCode) {
        this.poolId = Objects.requireNonNull(poolId, "poolId must not be null");
        this.poolCode = validatePoolCode(poolCode);
    }

    public static PoolView create(UUID poolId, String poolCode) {
        return new PoolView(poolId, poolCode);
    }

    public UUID poolId() {
        return poolId;
    }

    public String poolCode() {
        return poolCode;
    }

    public long totalStakeCents() {
        return totalStakeCents;
    }

    public Instant totalsUpdatedAt() {
        return totalsUpdatedAt;
    }

    public long declaredDividendCents() {
        return declaredDividendCents;
    }

    public Instant declaredDividendAt() {
        return declaredDividendAt;
    }

    public long settledPayoutCents() {
        return settledPayoutCents;
    }

    public Instant settlementUpdatedAt() {
        return settlementUpdatedAt;
    }

    public void updateTotals(long stakeCents, Instant updatedAt) {
        if (stakeCents < 0) {
            throw new IllegalArgumentException("stakeCents must be non-negative");
        }
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        if (totalsUpdatedAt != null && updatedAt.isBefore(totalsUpdatedAt)) {
            return;
        }
        this.totalStakeCents = stakeCents;
        this.totalsUpdatedAt = updatedAt;
    }

    public void declareDividend(long dividendCents, Instant declaredAt) {
        if (dividendCents < 0) {
            throw new IllegalArgumentException("dividendCents must be non-negative");
        }
        Objects.requireNonNull(declaredAt, "declaredAt must not be null");
        if (declaredDividendAt != null && declaredAt.isBefore(declaredDividendAt)) {
            return;
        }
        this.declaredDividendCents = dividendCents;
        this.declaredDividendAt = declaredAt;
    }

    public void applySettledPayout(long payoutCents, Instant updatedAt) {
        if (payoutCents < 0) {
            throw new IllegalArgumentException("payoutCents must be non-negative");
        }
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        if (settlementUpdatedAt != null && updatedAt.isBefore(settlementUpdatedAt)) {
            return;
        }
        this.settledPayoutCents = payoutCents;
        this.settlementUpdatedAt = updatedAt;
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
