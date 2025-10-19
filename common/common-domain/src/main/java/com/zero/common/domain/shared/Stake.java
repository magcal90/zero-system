package com.zero.common.domain.shared;

import java.math.RoundingMode;
import java.util.Objects;

/**
 * Represents the stake configuration for a bet: unit price, bet unit fraction, and number of combinations.
 * Total stake is derived and validated from these inputs.
 */
public final class Stake {

    private final Money unitPrice;
    private final BetUnit betUnit;
    private final int combinations;
    private final Money totalStake;

    private Stake(Money unitPrice,
                 BetUnit betUnit,
                 int combinations,
                 Money totalStake) {
        this.unitPrice = unitPrice;
        this.betUnit = betUnit;
        this.combinations = combinations;
        this.totalStake = totalStake;
    }

    public static Stake of(Money unitPrice, int combinations) {
        return of(unitPrice, BetUnit.ONE, combinations);
    }

    public static Stake of(Money unitPrice, BetUnit betUnit, int combinations) {
        Objects.requireNonNull(unitPrice, "unitPrice");
        Objects.requireNonNull(betUnit, "betUnit");
        if (combinations <= 0) {
            throw new IllegalArgumentException("combinations must be >= 1");
        }
        if (betUnit.toBigDecimal().compareTo(BetUnit.ZERO.toBigDecimal()) <= 0) {
            throw new IllegalArgumentException("betUnit must be > 0");
        }
        Money lineStake = unitPrice.multiply(betUnit.toBigDecimal(), RoundingMode.HALF_UP);
        Money total = lineStake.multiply(combinations);
        return new Stake(unitPrice, betUnit, combinations, total);
    }

    public static Stake of(Money unitPrice, BetUnit betUnit, int combinations, Money declaredTotal) {
        Stake stake = of(unitPrice, betUnit, combinations);
        if (!stake.totalStake.equals(declaredTotal)) {
            throw new IllegalArgumentException("declared total stake does not equal computed total");
        }
        return stake;
    }

    public Money unitPrice() {
        return unitPrice;
    }

    public BetUnit betUnit() {
        return betUnit;
    }

    public int combinations() {
        return combinations;
    }

    public Money lineStake() {
        return unitPrice.multiply(betUnit.toBigDecimal(), RoundingMode.HALF_UP);
    }

    public Money totalStake() {
        return totalStake;
    }
}
