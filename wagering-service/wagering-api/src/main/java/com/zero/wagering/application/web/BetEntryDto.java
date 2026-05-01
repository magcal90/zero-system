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
        @Positive BigDecimal betUnit,
        /** Optional legacy field; wagering derives base stake from bet-type rules */
        @Positive BigDecimal baseStake,
        /** Optional legacy field; wagering derives combinations from selection masks */
        @Min(1) Integer combinationsCount,
        /** Optional legacy field; wagering derives total stake from base stake, bet unit, and combinations */
        @Positive BigDecimal totalStake,
        /** Selection details for this bet (required) */
        @Valid @NotNull BetSelectionDto selection) {
}
