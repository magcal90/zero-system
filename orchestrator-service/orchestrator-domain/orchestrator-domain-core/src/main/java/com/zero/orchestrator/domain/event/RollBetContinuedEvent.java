package com.zero.orchestrator.domain.event;

import java.time.Instant;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record RollBetContinuedEvent(UUID eventId,
                                   UUID workflowId,
                                   UUID betId,
                                   int fromLeg,
                                   int toLeg,
                                   BigDecimal stakeAmount,
                                   String currency,
                                   String accountId,
                                   String channel,
                                   String nextPoolId,
                                   String selectionFormat,
                                   List<Long> placeMasks,
                                   Integer lineCount,
                                   int totalLegs,
                                   Instant occurredAt) implements WorkflowDomainEvent {
    public RollBetContinuedEvent {
        Objects.requireNonNull(eventId, "eventId must not be null");
        Objects.requireNonNull(workflowId, "workflowId must not be null");
        Objects.requireNonNull(betId, "betId must not be null");
        if (fromLeg < 0) {
            throw new IllegalArgumentException("fromLeg must be zero or positive");
        }
        if (toLeg <= 0) {
            throw new IllegalArgumentException("toLeg must be positive");
        }
        Objects.requireNonNull(stakeAmount, "stakeAmount must not be null");
        if (stakeAmount.signum() < 0) {
            throw new IllegalArgumentException("stakeAmount must not be negative");
        }
        Objects.requireNonNull(currency, "currency must not be null");
        selectionFormat = selectionFormat == null || selectionFormat.isBlank() ? "SIMPLE" : selectionFormat;
        placeMasks = placeMasks == null ? List.of() : List.copyOf(placeMasks);
        if (totalLegs <= 0) {
            throw new IllegalArgumentException("totalLegs must be positive");
        }
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }
}
