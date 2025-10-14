package com.zero.wagering.application.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/**
 * Data Transfer Object for bet entry information.
 * Used for creating and retrieving bet entries in the wagering system.
 */
public record BetEntryDto(
        /** Unique identifier for the bet, may be null for creation requests */
        String betId,
        /** Required identifier of the pool this bet belongs to */
        @NotBlank String poolId,
        /** Fraction of the stake for this bet (must be positive) */
        @Positive BigDecimal stakeFraction,
        /** Base stake amount (must be positive) */
        @Positive BigDecimal baseStake,
        /** Number of combinations in this bet (minimum 1) */
        @Min(1) int combinationsCount,
        /** Total stake amount for this bet (must be positive) */
        @Positive BigDecimal totalStake,
        /** Selection details for this bet (required) */
        @Valid @NotNull BetSelectionDto selection) {
}
