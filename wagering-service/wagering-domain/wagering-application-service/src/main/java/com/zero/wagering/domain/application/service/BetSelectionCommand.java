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

    private static final int MAX_MASK_SLOTS = 9;

    public BetSelectionCommand {
        Objects.requireNonNull(poolType, "poolType");
        selectionFormat = selectionFormat == null ? SelectionFormat.SIMPLE : selectionFormat;
        placeMasks = List.copyOf(Objects.requireNonNull(placeMasks, "placeMasks"));
        if (placeMasks.isEmpty()) {
            throw new IllegalArgumentException("placeMasks must contain at least one entry");
        }
        if (placeMasks.size() > MAX_MASK_SLOTS) {
            throw new IllegalArgumentException("placeMasks may not exceed " + MAX_MASK_SLOTS + " entries");
        }
        placeMasks.forEach(mask -> {
            if (mask == null) {
                throw new IllegalArgumentException("placeMasks must not contain null entries");
            }
        });
        if (lineCount != null && lineCount < 1) {
            throw new IllegalArgumentException("lineCount must be >= 1 when provided");
        }
        metadata = metadata == null ? Collections.emptyMap() : Map.copyOf(metadata);
    }
}
