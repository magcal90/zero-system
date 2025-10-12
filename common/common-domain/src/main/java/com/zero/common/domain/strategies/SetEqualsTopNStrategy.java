package com.zero.common.domain.strategies;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.WinningStrategy;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Strategy for unordered pools (e.g., Place, Trio) comparing sets of winning masks.
 */
public final class SetEqualsTopNStrategy implements WinningStrategy {

    @Override
    public boolean isWinningSelection(List<Long> winningMasks, BetSelection selection) {
        Set<Long> expected = new HashSet<>(winningMasks);
        return expected.containsAll(selection.placeMasks());
    }
}
