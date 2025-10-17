package com.zero.orchestrator.domain.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record RollBetContinuedEvent(UUID eventId,
                                   UUID workflowId,
                                   UUID betId,
                                   int nextLegNumber,
                                   Instant occurredAt) implements WorkflowDomainEvent {
    public RollBetContinuedEvent {
        eventId = Objects.requireNonNull(eventId, "eventId must not be null");
        workflowId = Objects.requireNonNull(workflowId, "workflowId must not be null");
        betId = Objects.requireNonNull(betId, "betId must not be null");
        if (nextLegNumber <= 0) {
            throw new IllegalArgumentException("nextLegNumber must be positive");
        }
        occurredAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }
}
