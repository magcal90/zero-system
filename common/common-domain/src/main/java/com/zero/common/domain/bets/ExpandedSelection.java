package com.zero.common.domain.bets;

import java.util.List;
import java.util.Objects;

/**
 * Canonical simple selection produced from a stored bitmap selection.
 */
public record ExpandedSelection(String selectionKey,
                                List<Long> placeMasks,
                                boolean ordered) {

    public ExpandedSelection {
        Objects.requireNonNull(selectionKey, "selectionKey");
        placeMasks = List.copyOf(Objects.requireNonNull(placeMasks, "placeMasks"));
        if (placeMasks.isEmpty()) {
            throw new IllegalArgumentException("placeMasks must contain at least one mask");
        }
    }
}
