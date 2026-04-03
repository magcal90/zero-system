package com.zero.orchestrator.application.port.in.command;

import com.zero.common.domain.events.settlement.LegSettlementOutcome;

import java.time.Instant;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

public record LegSettledCommand(UUID workflowId,
                                UUID betId,
                                int legNumber,
                                LegSettlementOutcome outcome,
                                boolean finalLeg,
                                Instant occurredAt,
                                BigDecimal carryForwardStake,
                                BigDecimal finalPayoutAmount,
                                String currency) {
    public LegSettledCommand(UUID workflowId,
                             UUID betId,
                             int legNumber,
                             LegSettlementOutcome outcome,
                             boolean finalLeg,
                             Instant occurredAt) {
        this(workflowId, betId, legNumber, outcome, finalLeg, occurredAt, BigDecimal.ZERO, null, "SGD");
    }

    public LegSettledCommand {
        workflowId = Objects.requireNonNull(workflowId, "workflowId must not be null");
        betId = Objects.requireNonNull(betId, "betId must not be null");
        outcome = Objects.requireNonNullElse(outcome, LegSettlementOutcome.WIN);
        if (legNumber <= 0) {
            throw new IllegalArgumentException("legNumber must be positive");
        }
        occurredAt = occurredAt == null ? Instant.now() : occurredAt;
        carryForwardStake = carryForwardStake == null || carryForwardStake.signum() < 0
                ? BigDecimal.ZERO
                : carryForwardStake;
        if (finalPayoutAmount != null && finalPayoutAmount.signum() < 0) {
            throw new IllegalArgumentException("finalPayoutAmount must not be negative");
        }
        currency = (currency == null || currency.isBlank()) ? "SGD" : currency;
    }
}
