package com.zero.orchestrator.application.port.in.command;

import java.time.Instant;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Collections;
import java.util.Objects;
import java.util.UUID;

public record StartWorkflowCommand(UUID workflowId,
                                   UUID betId,
                                   int totalLegs,
                                   Instant occurredAt,
                                   BigDecimal initialStakeAmount,
                                   String currency,
                                   String accountId,
                                   String channel,
                                   String selectionFormat,
                                   List<Long> placeMasks,
                                   Integer lineCount,
                                   Map<Integer, String> legPoolIds) {
    public StartWorkflowCommand(UUID workflowId,
                                UUID betId,
                                int totalLegs,
                                Instant occurredAt) {
        this(workflowId, betId, totalLegs, occurredAt, BigDecimal.ZERO, "SGD", null, null, null, List.of(), null, Map.of());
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
        selectionFormat = (selectionFormat == null || selectionFormat.isBlank()) ? "SIMPLE" : selectionFormat;
        placeMasks = placeMasks == null ? List.of() : List.copyOf(placeMasks);
        legPoolIds = legPoolIds == null ? Map.of() : Collections.unmodifiableMap(Map.copyOf(legPoolIds));
    }
}
