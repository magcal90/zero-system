package com.zero.common.domain.bets;


/**
 * Expansion mode for bet combination generation.
 * COMBINATION: order-insensitive (e.g., TRIO, QUADRO).
 * PERMUTATION: order-sensitive (e.g., TIERCE, QUARTET).
 */
public enum ExpansionMode {
    COMBINATION,
    PERMUTATION
}
