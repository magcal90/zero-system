package com.zero.orchestrator.domain.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record WorkflowCompletedEvent(UUID eventId,
                                     UUID workflowId,
                                     UUID betId,
                                     Instant occurredAt) implements WorkflowDomainEvent {
    public WorkflowCompletedEvent {
        eventId = Objects.requireNonNull(eventId, "eventId must not be null");
        workflowId = Objects.requireNonNull(workflowId, "workflowId must not be null");
        betId = Objects.requireNonNull(betId, "betId must not be null");
        occurredAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }
}
