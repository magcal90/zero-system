package com.zero.orchestrator.application.port.in.command;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record FailWorkflowCommand(UUID workflowId,
                                  String reason,
                                  Instant occurredAt) {
    public FailWorkflowCommand {
        workflowId = Objects.requireNonNull(workflowId, "workflowId must not be null");
        reason = Objects.requireNonNull(reason, "reason must not be null");
        occurredAt = occurredAt == null ? Instant.now() : occurredAt;
    }
}
