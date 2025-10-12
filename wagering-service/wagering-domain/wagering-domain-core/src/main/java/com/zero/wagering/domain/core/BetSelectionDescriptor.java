package com.zero.wagering.domain.core;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Transport structure describing the selection mask for a bet.
 */
public record BetSelectionDescriptor(
        BetPoolType poolType,
        SelectionFormat selectionFormat,
        List<Long> placeMasks,
        Integer lineCount,
        Map<String, String> metadata) {

    public BetSelectionDescriptor {
        Objects.requireNonNull(poolType, "poolType");
        selectionFormat = selectionFormat == null ? SelectionFormat.SIMPLE : selectionFormat;
        placeMasks = List.copyOf(Objects.requireNonNull(placeMasks, "placeMasks"));
        if (placeMasks.isEmpty()) {
            throw new IllegalArgumentException("placeMasks must contain at least one value");
        }
        metadata = metadata == null ? Collections.emptyMap() : Map.copyOf(metadata);
    }
}
