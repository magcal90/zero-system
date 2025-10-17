package com.zero.orchestrator.application.api.dto;

import com.zero.orchestrator.application.port.in.command.StartWorkflowCommand;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record StartWorkflowRequest(@NotNull UUID workflowId,
                                   @NotNull UUID betId,
                                   @Min(1) int totalLegs,
                                   Instant occurredAt) {

    public StartWorkflowCommand toCommand() {
        return new StartWorkflowCommand(workflowId, betId, totalLegs, occurredAt);
    }
}
