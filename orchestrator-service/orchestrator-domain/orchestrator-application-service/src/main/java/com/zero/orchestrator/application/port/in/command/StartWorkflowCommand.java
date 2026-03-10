package com.zero.orchestrator.application.port.in.command;

import java.time.Instant;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

public record StartWorkflowCommand(UUID workflowId,
                                   UUID betId,
                                   int totalLegs,
                                   Instant occurredAt,
                                   BigDecimal initialStakeAmount,
                                   String currency) {
    public StartWorkflowCommand(UUID workflowId,
                                UUID betId,
                                int totalLegs,
                                Instant occurredAt) {
        this(workflowId, betId, totalLegs, occurredAt, BigDecimal.ZERO, "SGD");
    }

    public StartWorkflowCommand {
        workflowId = Objects.requireNonNull(workflowId, "workflowId must not be null");
        betId = Objects.requireNonNull(betId, "betId must not be null");
        if (totalLegs <= 0) {
            throw new IllegalArgumentException("totalLegs must be positive");
        }
        occurredAt = occurredAt == null ? Instant.now() : occurredAt;
        initialStakeAmount = initialStakeAmount == null || initialStakeAmount.signum() < 0
                ? BigDecimal.ZERO
                : initialStakeAmount;
        currency = (currency == null || currency.isBlank()) ? "SGD" : currency;
    }
}
