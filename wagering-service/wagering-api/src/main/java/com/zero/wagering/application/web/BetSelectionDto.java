package com.zero.wagering.application.web;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Map;

public record BetSelectionDto(
        @NotNull BetPoolType poolType,
        SelectionFormat selectionFormat,
        @NotEmpty List<Long> placeMasks,
        Integer lineCount,
        Map<String, String> metadata) {
}
