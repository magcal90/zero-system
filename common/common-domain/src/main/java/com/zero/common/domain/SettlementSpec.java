package com.zero.common.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * Settlement configuration parameters for a bet type.
 */
public final class SettlementSpec {

    private final String strategy;
    private final BigDecimal commissionRate;
    private final List<String> winningConditions;

    public SettlementSpec(String strategy, BigDecimal commissionRate, List<String> winningConditions) {
        this.strategy = Objects.requireNonNull(strategy, "strategy");
        this.commissionRate = Objects.requireNonNull(commissionRate, "commissionRate");
        this.winningConditions = List.copyOf(Objects.requireNonNull(winningConditions, "winningConditions"));
    }

    public String strategy() {
        return strategy;
    }

    public BigDecimal commissionRate() {
        return commissionRate;
    }

    public List<String> winningConditions() {
        return winningConditions;
    }
}
