package com.zero.orchestrator.application.api.dto;

import com.zero.orchestrator.application.port.in.command.FailWorkflowCommand;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.UUID;

public record FailWorkflowRequest(@NotBlank String reason,
                                  Instant occurredAt) {
    public FailWorkflowCommand toCommand(UUID workflowId) {
        return new FailWorkflowCommand(workflowId, reason, occurredAt);
    }
}
