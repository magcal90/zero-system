package com.zero.wagering.application.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record BetEntryDto(
        String betId,
        @NotBlank String poolId,
        @Positive BigDecimal stakeFraction,
        @Positive BigDecimal baseStake,
        @Min(1) int combinationsCount,
        @Positive BigDecimal totalStake,
        @Valid @NotNull BetSelectionDto selection) {
}
