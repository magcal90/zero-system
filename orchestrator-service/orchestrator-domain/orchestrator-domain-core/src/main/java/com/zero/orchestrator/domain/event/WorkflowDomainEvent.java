package com.zero.orchestrator.domain.event;

import java.time.Instant;
import java.util.UUID;

public interface WorkflowDomainEvent {
    UUID eventId();
    UUID workflowId();
    Instant occurredAt();
}
