package com.zero.wagering.domain.application.service;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * DTO for a single bet entry on an inbound ticket.
 */
public record BetEntryCommand(
        String betId,
        String poolId,
        BigDecimal betUnit,
        BigDecimal baseStake,
        int combinationsCount,
        BigDecimal totalStake,
        BetSelectionCommand selection) {

    public BetEntryCommand {
        Objects.requireNonNull(poolId, "poolId");
        if (poolId.isBlank()) {
            throw new IllegalArgumentException("poolId must not be blank");
        }
        Objects.requireNonNull(betUnit, "betUnit");
        Objects.requireNonNull(baseStake, "baseStake");
        Objects.requireNonNull(totalStake, "totalStake");
        Objects.requireNonNull(selection, "selection");
        if (betUnit.signum() <= 0) {
            throw new IllegalArgumentException("betUnit must be > 0");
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
