package com.zero.common.domain.bets;

import java.util.List;
import java.util.Objects;

/**
 * Canonical simple selection produced from a stored bitmap selection.
 */
public record ExpandedSelection(String selectionKey,
                                List<Long> placeMasks,
                                boolean ordered,
                                CanonicalSelectionRef selectionRef) {

    public ExpandedSelection(String selectionKey, List<Long> placeMasks, boolean ordered) {
        this(selectionKey, placeMasks, ordered, ordered
                ? CanonicalSelectionRef.ordered(placeMasks)
                : CanonicalSelectionRef.unordered(placeMasks));
    }

    public ExpandedSelection {
        Objects.requireNonNull(selectionKey, "selectionKey");
        placeMasks = List.copyOf(Objects.requireNonNull(placeMasks, "placeMasks"));
        if (placeMasks.isEmpty()) {
            throw new IllegalArgumentException("placeMasks must contain at least one mask");
        }
        selectionRef = Objects.requireNonNull(selectionRef, "selectionRef");
    }
}
