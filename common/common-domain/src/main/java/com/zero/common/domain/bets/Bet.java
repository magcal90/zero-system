package com.zero.common.domain.bets;

import com.zero.common.domain.BetSelection;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Bet aggregate root per bet.yaml specification.
 */
public final class Bet {

    private final String betId;
    private final String accountId;
    private final String poolId;
    private final List<BetSelection> selections;
    private final BigDecimal stakeFraction;
    private final BigDecimal baseStake;
    private final int combinationsCount;
    private final BigDecimal totalStake;
    private final BetStatus status;
    private final Instant createdAt;

    public Bet(String betId,
               String accountId,
               String poolId,
               List<BetSelection> selections,
               BigDecimal stakeFraction,
               BigDecimal baseStake,
               int combinationsCount,
               BigDecimal totalStake,
               BetStatus status,
               Instant createdAt) {
        this.betId = Objects.requireNonNull(betId, "betId");
        this.accountId = Objects.requireNonNull(accountId, "accountId");
        this.poolId = Objects.requireNonNull(poolId, "poolId");
        this.selections = List.copyOf(Objects.requireNonNull(selections, "selections"));
        if (selections.isEmpty()) {
            throw new IllegalArgumentException("selections must contain at least one entry");
        }
        this.stakeFraction = requirePositive(stakeFraction, "stakeFraction");
        this.baseStake = requirePositive(baseStake, "baseStake");
        if (combinationsCount < 1) {
            throw new IllegalArgumentException("combinationsCount must be >= 1");
        }
        this.combinationsCount = combinationsCount;
        this.totalStake = requirePositive(totalStake, "totalStake");
        this.status = Objects.requireNonNull(status, "status");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    private static BigDecimal requirePositive(BigDecimal value, String field) {
        Objects.requireNonNull(value, field);
        if (value.signum() <= 0) {
            throw new IllegalArgumentException(field + " must be greater than zero");
        }
        return value;
    }

    public String betId() {
        return betId;
    }

    public String accountId() {
        return accountId;
    }

    public String poolId() {
        return poolId;
    }

    public List<BetSelection> selections() {
        return selections;
    }

    public BigDecimal stakeFraction() {
        return stakeFraction;
    }

    public BigDecimal baseStake() {
        return baseStake;
    }

    public int combinationsCount() {
        return combinationsCount;
    }

    public BigDecimal totalStake() {
        return totalStake;
    }

    public BetStatus status() {
        return status;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
