package com.zero.pool.domain.core;

import com.zero.common.domain.bets.BetPoolType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

/**
 * Aggregate representing the lifecycle and configuration of a tote pool.
 */
public final class PoolDefinition {

    private final String poolId;
    private final String raceId;
    private final BetPoolType poolType;
    private PoolStatus status;
    private BigDecimal commissionRate;
    private final BigDecimal minimumStake;
    private final String currency;
    private final Instant createdAt;
    private Instant updatedAt;

    private PoolDefinition(String poolId,
                           String raceId,
                           BetPoolType poolType,
                           PoolStatus status,
                           BigDecimal commissionRate,
                           BigDecimal minimumStake,
                           String currency,
                           Instant createdAt,
                           Instant updatedAt) {
        this.poolId = Objects.requireNonNull(poolId, "poolId");
        this.raceId = Objects.requireNonNull(raceId, "raceId");
        this.poolType = Objects.requireNonNull(poolType, "poolType");
        this.status = status == null ? PoolStatus.DRAFT : status;
        this.commissionRate = normalizeRate(commissionRate);
        this.minimumStake = minimumStake == null ? BigDecimal.ONE : minimumStake;
        this.currency = currency == null ? "HKD" : currency.toUpperCase(Locale.ROOT);
        this.createdAt = createdAt == null ? Instant.now() : createdAt;
        this.updatedAt = updatedAt == null ? this.createdAt : updatedAt;
    }

    public static PoolDefinition create(String poolId,
                                        String raceId,
                                        BetPoolType poolType,
                                        BigDecimal commissionRate,
                                        BigDecimal minimumStake,
                                        String currency) {
        return new PoolDefinition(poolId, raceId, poolType, PoolStatus.DRAFT, commissionRate, minimumStake, currency, Instant.now(), Instant.now());
    }

    public static PoolDefinition restore(String poolId,
                                         String raceId,
                                         BetPoolType poolType,
                                         PoolStatus status,
                                         BigDecimal commissionRate,
                                         BigDecimal minimumStake,
                                         String currency,
                                         Instant createdAt,
                                         Instant updatedAt) {
        return new PoolDefinition(poolId, raceId, poolType, status, commissionRate, minimumStake, currency, createdAt, updatedAt);
    }

    public PoolDefinition activate() {
        if (status == PoolStatus.CANCELLED) {
            throw new IllegalStateException("Cancelled pool cannot be activated");
        }
        if (status == PoolStatus.RESULTED) {
            throw new IllegalStateException("Resulted pool cannot be re-activated");
        }
        status = PoolStatus.ACTIVE;
        touch();
        return this;
    }

    public PoolDefinition lock() {
        ensureTransitionAllowed();
        status = PoolStatus.LOCKED;
        touch();
        return this;
    }

    public PoolDefinition cancel() {
        status = PoolStatus.CANCELLED;
        touch();
        return this;
    }

    public PoolDefinition markResulted() {
        status = PoolStatus.RESULTED;
        touch();
        return this;
    }

    public PoolDefinition updateCommission(BigDecimal rate) {
        this.commissionRate = normalizeRate(rate);
        touch();
        return this;
    }

    private void ensureTransitionAllowed() {
        if (status == PoolStatus.CANCELLED) {
            throw new IllegalStateException("Pool is cancelled");
        }
        if (status == PoolStatus.RESULTED) {
            throw new IllegalStateException("Pool already resulted");
        }
    }

    private BigDecimal normalizeRate(BigDecimal rate) {
        if (rate == null) {
            return new BigDecimal("0.18");
        }
        if (rate.signum() < 0 || rate.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("commissionRate must be between 0 and 1");
        }
        return rate;
    }

    private void touch() {
        updatedAt = Instant.now();
    }

    public String poolId() {
        return poolId;
    }

    public String raceId() {
        return raceId;
    }

    public BetPoolType poolType() {
        return poolType;
    }

    public PoolStatus status() {
        return status;
    }

    public BigDecimal commissionRate() {
        return commissionRate;
    }

    public BigDecimal minimumStake() {
        return minimumStake;
    }

    public String currency() {
        return currency;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
