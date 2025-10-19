package com.zero.orchestrator.domain.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record WorkflowFailedEvent(UUID eventId,
                                  UUID workflowId,
                                  String reason,
                                  Instant occurredAt) implements WorkflowDomainEvent {
    public WorkflowFailedEvent {
        eventId = Objects.requireNonNull(eventId, "eventId must not be null");
        workflowId = Objects.requireNonNull(workflowId, "workflowId must not be null");
        reason = Objects.requireNonNull(reason, "reason must not be null");
        occurredAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }
}
