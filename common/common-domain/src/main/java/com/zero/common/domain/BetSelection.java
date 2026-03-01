package com.zero.common.domain;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Canonical representation of a bet selection payload as described in the betSelection schema.
 * Stores place masks as 64-bit bitmaps while exposing helpers to surface the JSON hex representation.
 */
public record BetSelection(BetPoolType poolType,
                           SelectionFormat selectionFormat,
                           List<Long> placeMasks,
                           Integer lineCount,
                           Map<String, String> metadata) {

    private static final int MAX_MASK_SLOTS = 9;

    public BetSelection {
        Objects.requireNonNull(poolType, "poolType");
        selectionFormat = selectionFormat != null ? selectionFormat : SelectionFormat.SIMPLE;
        placeMasks = List.copyOf(Objects.requireNonNull(placeMasks, "placeMasks"));
        if (placeMasks.isEmpty()) {
            throw new IllegalArgumentException("placeMasks must contain at least one mask");
        }
        if (placeMasks.size() > MAX_MASK_SLOTS) {
            throw new IllegalArgumentException("placeMasks may not exceed " + MAX_MASK_SLOTS + " entries");
        }
        placeMasks.forEach(mask -> {
            if (mask == null) {
                throw new IllegalArgumentException("placeMasks must not contain null entries");
            }
            // Keep signed long values as-is: bit 63 (runner 64) is represented by Long.MIN_VALUE.
            // The mask is interpreted as an unsigned 64-bit bitmap by downstream logic.
        });
        if (lineCount != null && lineCount < 1) {
            throw new IllegalArgumentException("lineCount must be >= 1 when provided");
        }
        metadata = metadata == null ? Collections.emptyMap() : Map.copyOf(metadata);
    }

    public BetSelection(BetPoolType poolType, List<Long> placeMasks) {
        this(poolType, SelectionFormat.SIMPLE, placeMasks, null, Collections.emptyMap());
    }

    public BetSelection(BetPoolType poolType, SelectionFormat selectionFormat, List<Long> placeMasks) {
        this(poolType, selectionFormat, placeMasks, null, Collections.emptyMap());
    }

    /**
     * Returns an immutable view of the place masks using the canonical 0x-prefixed hexadecimal format.
     */
    public List<String> placeMasksHex() {
        return placeMasks.stream()
                .map(mask -> String.format("0x%016X", mask))
                .collect(Collectors.toUnmodifiableList());
    }
}
