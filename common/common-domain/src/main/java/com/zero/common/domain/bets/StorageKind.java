package com.zero.common.domain.bets;

/**
 * How a bet type persists its selection bitmaps inside `BetSelection.masks`.
 */
public enum StorageKind {
    /**
     * A single unordered mask (or a small set of grouped masks for banker/system semantics).
     */
    UNION_MASK,
    /**
     * Ordered positions where each entry in the list represents a finishing place mask.
     */
    POSITION_MASKS,
    /**
     * Multi-leg selections where each leg contributes one or more masks.
     */
    MULTI_LEG_UNION_MASK
}
