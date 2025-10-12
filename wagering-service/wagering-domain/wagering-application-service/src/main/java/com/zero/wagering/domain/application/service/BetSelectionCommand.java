package com.zero.wagering.domain.application.service;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * DTO describing a bet selection received from the northbound API.
 */
public record BetSelectionCommand(
        BetPoolType poolType,
        SelectionFormat selectionFormat,
        List<Long> placeMasks,
        Integer lineCount,
        Map<String, String> metadata) {

    public BetSelectionCommand {
        Objects.requireNonNull(poolType, "poolType");
        placeMasks = List.copyOf(Objects.requireNonNull(placeMasks, "placeMasks"));
        if (placeMasks.isEmpty()) {
            throw new IllegalArgumentException("placeMasks must contain at least one entry");
        }
        metadata = metadata == null ? Collections.emptyMap() : Map.copyOf(metadata);
    }
}
