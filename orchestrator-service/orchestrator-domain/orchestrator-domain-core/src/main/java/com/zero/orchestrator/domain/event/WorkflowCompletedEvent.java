package com.zero.orchestrator.domain.event;

import java.time.Instant;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

public record WorkflowCompletedEvent(UUID eventId,
                                     UUID workflowId,
                                     UUID betId,
                                     String finalStatus,
                                     BigDecimal finalPayoutAmount,
                                     String currency,
                                     Instant occurredAt) implements WorkflowDomainEvent {
    public WorkflowCompletedEvent {
        eventId = Objects.requireNonNull(eventId, "eventId must not be null");
        workflowId = Objects.requireNonNull(workflowId, "workflowId must not be null");
        betId = Objects.requireNonNull(betId, "betId must not be null");
        finalStatus = Objects.requireNonNull(finalStatus, "finalStatus must not be null");
        if (!"WON".equals(finalStatus) && !"LOST".equals(finalStatus)) {
            throw new IllegalArgumentException("finalStatus must be WON or LOST");
        }
        finalPayoutAmount = Objects.requireNonNull(finalPayoutAmount, "finalPayoutAmount must not be null");
        if (finalPayoutAmount.signum() < 0) {
            throw new IllegalArgumentException("finalPayoutAmount must not be negative");
        }
        currency = Objects.requireNonNull(currency, "currency must not be null");
        occurredAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }
}
