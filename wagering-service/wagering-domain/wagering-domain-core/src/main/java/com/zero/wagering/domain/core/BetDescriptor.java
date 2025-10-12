package com.zero.wagering.domain.core;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Canonical description of a prospective bet supplied by the application/service layer.
 */
public record BetDescriptor(
        String betId,
        String poolId,
        BigDecimal stakeFraction,
        BigDecimal baseStake,
        int combinationsCount,
        BigDecimal totalStake,
        BetSelectionDescriptor selection) {

    public BetDescriptor {
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(stakeFraction, "stakeFraction");
        Objects.requireNonNull(baseStake, "baseStake");
        Objects.requireNonNull(totalStake, "totalStake");
        Objects.requireNonNull(selection, "selection");
        if (stakeFraction.signum() <= 0) {
            throw new IllegalArgumentException("stakeFraction must be > 0");
        }
        if (baseStake.signum() <= 0) {
            throw new IllegalArgumentException("baseStake must be > 0");
        }
        if (totalStake.signum() <= 0) {
            throw new IllegalArgumentException("totalStake must be > 0");
        }
        if (combinationsCount < 1) {
            throw new IllegalArgumentException("combinationsCount must be >= 1");
        }
    }
}
