package com.zero.orchestrator.messaging;

import com.zero.common.domain.events.settlement.LegSettlementOutcome;
import com.zero.orchestrator.application.port.in.command.LegSettledCommand;
import com.zero.orchestrator.application.service.WorkflowService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Coordinates LegSettled events with the workflow service so the next leg of a roll bet can begin.
 */
@Component
class RollBetProcessor {

    private static final Logger LOGGER = LoggerFactory.getLogger(RollBetProcessor.class);

    private final WorkflowService workflowService;

    RollBetProcessor(WorkflowService workflowService) {
        this.workflowService = Objects.requireNonNull(workflowService, "workflowService must not be null");
    }

    void handleLegSettled(UUID workflowId,
                          UUID betId,
                          int legNumber,
                          LegSettlementOutcome outcome,
                          boolean finalLeg,
                          Instant occurredAt) {
        Objects.requireNonNull(workflowId, "workflowId must not be null");
        Objects.requireNonNull(betId, "betId must not be null");
        Objects.requireNonNull(outcome, "outcome must not be null");
        Instant effectiveTime = Objects.requireNonNullElseGet(occurredAt, Instant::now);

        LOGGER.debug("Processing leg {} for workflow {} (bet {}) outcome={} finalLeg={}",
                legNumber, workflowId, betId, outcome, finalLeg);

        LegSettledCommand command = new LegSettledCommand(
                workflowId,
                betId,
                legNumber,
                outcome,
                finalLeg,
                effectiveTime
        );

        workflowService.recordLegSettled(command);
    }
}
