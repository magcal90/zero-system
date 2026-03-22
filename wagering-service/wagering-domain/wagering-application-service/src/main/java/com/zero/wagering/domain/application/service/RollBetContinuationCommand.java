package com.zero.wagering.domain.application.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

public record RollBetContinuationCommand(String rollBetId,
                                         int toLeg,
                                         int totalLegs,
                                         String poolId,
                                         String accountId,
                                         String channel,
                                         String currency,
                                         String selectionFormat,
                                         List<Long> placeMasks,
                                         Integer lineCount,
                                         BigDecimal stakeAmount) {
    public RollBetContinuationCommand {
        rollBetId = Objects.requireNonNull(rollBetId, "rollBetId");
        poolId = Objects.requireNonNull(poolId, "poolId");
        accountId = Objects.requireNonNull(accountId, "accountId");
        if (toLeg <= 0) {
            throw new IllegalArgumentException("toLeg must be positive");
        }
        if (totalLegs <= 0) {
            throw new IllegalArgumentException("totalLegs must be positive");
        }
        channel = (channel == null || channel.isBlank()) ? "ONLINE" : channel;
        currency = (currency == null || currency.isBlank()) ? "HKD" : currency;
        selectionFormat = (selectionFormat == null || selectionFormat.isBlank()) ? "SIMPLE" : selectionFormat;
        placeMasks = placeMasks == null || placeMasks.isEmpty() ? List.of(1L) : List.copyOf(placeMasks);
        stakeAmount = stakeAmount == null ? BigDecimal.ZERO : stakeAmount;
        if (stakeAmount.signum() < 0) {
            throw new IllegalArgumentException("stakeAmount must be >= 0");
        }
    }
}
