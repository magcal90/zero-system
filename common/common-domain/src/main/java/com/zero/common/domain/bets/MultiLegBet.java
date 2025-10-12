package com.zero.common.domain.bets;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Multi-leg bet aggregate supporting roll bet semantics.
 */
public final class MultiLegBet {

    private final String rollBetId;
    private final String accountId;
    private final MultiLegBetProduct product;
    private final List<MultiLegBetLeg> legs;
    private final BigDecimal initialStake;
    private final BigDecimal currentStake;
    private final MultiLegBetStatus status;
    private final Instant createdAt;

    public MultiLegBet(String rollBetId,
                       String accountId,
                       MultiLegBetProduct product,
                       List<MultiLegBetLeg> legs,
                       BigDecimal initialStake,
                       BigDecimal currentStake,
                       MultiLegBetStatus status,
                       Instant createdAt) {
        this.rollBetId = Objects.requireNonNull(rollBetId, "rollBetId");
        this.accountId = Objects.requireNonNull(accountId, "accountId");
        this.product = Objects.requireNonNull(product, "product");
        this.legs = List.copyOf(Objects.requireNonNull(legs, "legs"));
        this.initialStake = Objects.requireNonNull(initialStake, "initialStake");
        this.currentStake = Objects.requireNonNull(currentStake, "currentStake");
        this.status = Objects.requireNonNull(status, "status");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public String rollBetId() {
        return rollBetId;
    }

    public String accountId() {
        return accountId;
    }

    public MultiLegBetProduct product() {
        return product;
    }

    public List<MultiLegBetLeg> legs() {
        return legs;
    }

    public BigDecimal initialStake() {
        return initialStake;
    }

    public BigDecimal currentStake() {
        return currentStake;
    }

    public MultiLegBetStatus status() {
        return status;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
