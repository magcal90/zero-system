package com.zero.common.domain;

import java.util.List;

/**
 * Minimal strategy contract for settlement engines to determine winners.
 */
@FunctionalInterface
public interface WinningStrategy {

    boolean isWinningSelection(List<Long> winningMasks, BetSelection selection);
}
