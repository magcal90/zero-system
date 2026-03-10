package com.zero.orchestrator.domain.model;

import com.zero.common.domain.events.settlement.LegSettlementOutcome;
import com.zero.orchestrator.domain.event.RollBetContinuedEvent;
import com.zero.orchestrator.domain.event.WorkflowCompletedEvent;
import com.zero.orchestrator.domain.event.WorkflowDomainEvent;
import com.zero.orchestrator.domain.event.WorkflowFailedEvent;

import java.time.Instant;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Aggregate root orchestrating multi-leg betting workflows.
 */
public final class Workflow {

    private final UUID workflowId;
    private final UUID betId;
    private final int totalLegs;
    private int currentLeg;
    private WorkflowStatus status;
    private Instant createdAt;
    private Instant updatedAt;
    private String failureReason;

    private final List<WorkflowDomainEvent> domainEvents = new ArrayList<>();

    private Workflow(UUID workflowId,
                     UUID betId,
                     int totalLegs,
                     WorkflowStatus status,
                     Instant createdAt,
                     Instant updatedAt) {
        this.workflowId = Objects.requireNonNull(workflowId, "workflowId must not be null");
        this.betId = Objects.requireNonNull(betId, "betId must not be null");
        if (totalLegs <= 0) {
            throw new IllegalArgumentException("totalLegs must be positive");
        }
        this.totalLegs = totalLegs;
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        this.currentLeg = 0;
    }

    public static Workflow start(UUID workflowId,
                                 UUID betId,
                                 int totalLegs,
                                 Instant createdAt) {
        return start(workflowId, betId, totalLegs, createdAt, BigDecimal.ZERO, "SGD");
    }

    public static Workflow start(UUID workflowId,
                                 UUID betId,
                                 int totalLegs,
                                 Instant createdAt,
                                 BigDecimal initialStakeAmount,
                                 String currency) {
        Workflow workflow = new Workflow(workflowId, betId, totalLegs, WorkflowStatus.IN_PROGRESS, createdAt, createdAt);
        WorkflowDomainEvent event = new RollBetContinuedEvent(
                UUID.randomUUID(),
                workflowId,
                betId,
                0,
                1,
                sanitizeAmount(initialStakeAmount),
                sanitizeCurrency(currency),
                createdAt
        );
        workflow.domainEvents.add(event);
        return workflow;
    }

    public UUID workflowId() {
        return workflowId;
    }

    public UUID betId() {
        return betId;
    }

    public int totalLegs() {
        return totalLegs;
    }

    public int currentLeg() {
        return currentLeg;
    }

    public WorkflowStatus status() {
        return status;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    public String failureReason() {
        return failureReason;
    }

    public void recordLegSettled(int legNumber,
                                 LegSettlementOutcome outcome,
                                 boolean finalLeg,
                                 Instant occurredAt) {
        recordLegSettled(legNumber, outcome, finalLeg, occurredAt, BigDecimal.ZERO, null, "SGD");
    }

    public void recordLegSettled(int legNumber,
                                 LegSettlementOutcome outcome,
                                 boolean finalLeg,
                                 Instant occurredAt,
                                 BigDecimal carryForwardStake,
                                 BigDecimal finalPayoutAmount,
                                 String currency) {
        if (status == WorkflowStatus.COMPLETED || status == WorkflowStatus.FAILED) {
            throw new WorkflowLifecycleException("Workflow %s already finished".formatted(workflowId));
        }
        if (legNumber <= currentLeg) {
            return;
        }
        if (legNumber > totalLegs) {
            throw new WorkflowLifecycleException("Leg number %d exceeds total legs %d".formatted(legNumber, totalLegs));
        }
        Objects.requireNonNull(outcome, "outcome must not be null");
        int previousLeg = currentLeg;
        currentLeg = legNumber;
        updatedAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        boolean shouldComplete = finalLeg
                || outcome == LegSettlementOutcome.LOSS
                || currentLeg >= totalLegs;
        String resolvedCurrency = sanitizeCurrency(currency);
        if (shouldComplete) {
            status = WorkflowStatus.COMPLETED;
            boolean won = outcome != LegSettlementOutcome.LOSS;
            BigDecimal payout = won
                    ? sanitizeAmount(finalPayoutAmount != null ? finalPayoutAmount : carryForwardStake)
                    : BigDecimal.ZERO;
            domainEvents.add(new WorkflowCompletedEvent(
                    UUID.randomUUID(),
                    workflowId,
                    betId,
                    won ? "WON" : "LOST",
                    payout,
                    resolvedCurrency,
                    occurredAt
            ));
            return;
        }
        status = WorkflowStatus.WAITING_NEXT_LEG;
        domainEvents.add(new RollBetContinuedEvent(
                UUID.randomUUID(),
                workflowId,
                betId,
                previousLeg,
                currentLeg + 1,
                sanitizeAmount(carryForwardStake),
                resolvedCurrency,
                occurredAt
        ));
    }

    public void markFailed(String reason, Instant occurredAt) {
        if (status == WorkflowStatus.COMPLETED) {
            throw new WorkflowLifecycleException("Completed workflow %s cannot fail".formatted(workflowId));
        }
        status = WorkflowStatus.FAILED;
        failureReason = reason;
        updatedAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        domainEvents.add(new WorkflowFailedEvent(UUID.randomUUID(), workflowId, reason, occurredAt));
    }

    private static BigDecimal sanitizeAmount(BigDecimal amount) {
        if (amount == null || amount.signum() < 0) {
            return BigDecimal.ZERO;
        }
        return amount;
    }

    private static String sanitizeCurrency(String currency) {
        return currency == null || currency.isBlank() ? "SGD" : currency;
    }

    public List<WorkflowDomainEvent> pullDomainEvents() {
        if (domainEvents.isEmpty()) {
            return List.of();
        }
        List<WorkflowDomainEvent> snapshot = Collections.unmodifiableList(new ArrayList<>(domainEvents));
        domainEvents.clear();
        return snapshot;
    }

    public static Workflow restore(UUID workflowId,
                                   UUID betId,
                                   int totalLegs,
                                   int currentLeg,
                                   WorkflowStatus status,
                                   Instant createdAt,
                                   Instant updatedAt,
                                   String failureReason) {
        Workflow workflow = new Workflow(workflowId, betId, totalLegs, status, createdAt, updatedAt);
        workflow.currentLeg = currentLeg;
        workflow.failureReason = failureReason;
        return workflow;
    }
}
