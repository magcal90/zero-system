package com.zero.common.domain.strategies;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.WinningStrategy;

import java.util.List;

/**
 * Strategy for ordered pools (e.g., Exacta, Quartet) evaluating whether a selection matches the top-N finishing order.
 */
public final class OrderedEqualsTopNStrategy implements WinningStrategy {

    private final List<Long> requiredOrder;

    public OrderedEqualsTopNStrategy(List<Long> requiredOrder) {
        this.requiredOrder = List.copyOf(requiredOrder);
    }

    @Override
    public boolean isWinningSelection(List<Long> winningMasks, BetSelection selection) {
        return selection.placeMasks().equals(requiredOrder);
    }
}
