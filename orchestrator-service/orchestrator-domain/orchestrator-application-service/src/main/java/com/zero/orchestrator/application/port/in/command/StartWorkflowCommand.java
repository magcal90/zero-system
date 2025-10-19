package com.zero.orchestrator.application.port.in.command;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record StartWorkflowCommand(UUID workflowId,
                                   UUID betId,
                                   int totalLegs,
                                   Instant occurredAt) {
    public StartWorkflowCommand {
        workflowId = Objects.requireNonNull(workflowId, "workflowId must not be null");
        betId = Objects.requireNonNull(betId, "betId must not be null");
        if (totalLegs <= 0) {
            throw new IllegalArgumentException("totalLegs must be positive");
        }
        occurredAt = occurredAt == null ? Instant.now() : occurredAt;
    }
}
