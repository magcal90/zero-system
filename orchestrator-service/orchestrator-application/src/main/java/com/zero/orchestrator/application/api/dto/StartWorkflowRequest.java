package com.zero.orchestrator.application.api.dto;

import com.zero.orchestrator.application.port.in.command.StartWorkflowCommand;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record StartWorkflowRequest(@NotNull UUID workflowId,
                                   @NotNull UUID betId,
                                   @Min(1) int totalLegs,
                                   Instant occurredAt,
                                   BigDecimal initialStakeAmount,
                                   String currency) {
    public StartWorkflowRequest(UUID workflowId,
                                UUID betId,
                                int totalLegs,
                                Instant occurredAt) {
        this(workflowId, betId, totalLegs, occurredAt, BigDecimal.ZERO, "SGD");
    }

    public StartWorkflowCommand toCommand() {
        return new StartWorkflowCommand(
                workflowId,
                betId,
                totalLegs,
                occurredAt,
                initialStakeAmount,
                currency,
                null,
                null,
                null,
                java.util.List.of(),
                null,
                java.util.Map.of()
        );
    }
}
