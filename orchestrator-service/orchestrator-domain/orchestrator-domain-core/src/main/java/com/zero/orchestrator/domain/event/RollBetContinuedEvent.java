package com.zero.orchestrator.domain.event;

import java.time.Instant;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

public record RollBetContinuedEvent(UUID eventId,
                                   UUID workflowId,
                                   UUID betId,
                                   int fromLeg,
                                   int toLeg,
                                   BigDecimal stakeAmount,
                                   String currency,
                                   Instant occurredAt) implements WorkflowDomainEvent {
    public RollBetContinuedEvent {
        eventId = Objects.requireNonNull(eventId, "eventId must not be null");
        workflowId = Objects.requireNonNull(workflowId, "workflowId must not be null");
        betId = Objects.requireNonNull(betId, "betId must not be null");
        if (fromLeg < 0) {
            throw new IllegalArgumentException("fromLeg must be zero or positive");
        }
        if (toLeg <= 0) {
            throw new IllegalArgumentException("toLeg must be positive");
        }
        stakeAmount = Objects.requireNonNull(stakeAmount, "stakeAmount must not be null");
        if (stakeAmount.signum() < 0) {
            throw new IllegalArgumentException("stakeAmount must not be negative");
        }
        currency = Objects.requireNonNull(currency, "currency must not be null");
        occurredAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }
}
