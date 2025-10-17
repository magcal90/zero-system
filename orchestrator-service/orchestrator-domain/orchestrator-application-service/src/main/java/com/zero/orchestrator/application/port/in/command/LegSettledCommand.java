package com.zero.orchestrator.application.port.in.command;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record LegSettledCommand(UUID workflowId,
                                UUID betId,
                                int legNumber,
                                Instant occurredAt) {
    public LegSettledCommand {
        workflowId = Objects.requireNonNull(workflowId, "workflowId must not be null");
        betId = Objects.requireNonNull(betId, "betId must not be null");
        if (legNumber <= 0) {
            throw new IllegalArgumentException("legNumber must be positive");
        }
        occurredAt = occurredAt == null ? Instant.now() : occurredAt;
    }
}
