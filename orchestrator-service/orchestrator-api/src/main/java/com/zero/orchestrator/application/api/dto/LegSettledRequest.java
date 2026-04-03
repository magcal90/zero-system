package com.zero.orchestrator.application.api.dto;

import com.zero.common.domain.events.settlement.LegSettlementOutcome;
import com.zero.orchestrator.application.port.in.command.LegSettledCommand;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LegSettledRequest(@NotNull UUID betId,
                                @Min(1) int legNumber,
                                Instant occurredAt,
                                LegSettlementOutcome outcome,
                                Boolean finalLeg,
                                BigDecimal carryForwardStake,
                                BigDecimal finalPayoutAmount,
                                String currency) {
    public LegSettledRequest(UUID betId,
                             int legNumber,
                             Instant occurredAt,
                             LegSettlementOutcome outcome,
                             Boolean finalLeg) {
        this(betId, legNumber, occurredAt, outcome, finalLeg, BigDecimal.ZERO, null, "SGD");
    }

    public LegSettledCommand toCommand(UUID workflowId) {
        return new LegSettledCommand(
                workflowId,
                betId,
                legNumber,
                outcome == null ? LegSettlementOutcome.WIN : outcome,
                finalLeg != null && finalLeg,
                occurredAt,
                carryForwardStake,
                finalPayoutAmount,
                currency
        );
    }
}
