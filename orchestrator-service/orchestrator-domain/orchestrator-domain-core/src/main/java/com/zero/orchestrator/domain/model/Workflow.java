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
import java.util.Map;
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
    private String failureReason = "";
    private String accountId;
    private String channel;
    private String selectionFormat;
    private List<Long> placeMasks;
    private Integer lineCount;
    private Map<Integer, String> legPoolIds;
    private String workflowCurrency;

    private final List<WorkflowDomainEvent> domainEvents = new ArrayList<>();

    private Workflow(UUID workflowId,
                     UUID betId,
                     int totalLegs,
                     WorkflowStatus status,
                     Instant createdAt,
                     Instant updatedAt,
                     String accountId,
                     String channel,
                     String selectionFormat,
                     List<Long> placeMasks,
                     Integer lineCount,
                     Map<Integer, String> legPoolIds,
                     String workflowCurrency) {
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
        this.accountId = accountId;
        this.channel = channel;
        this.selectionFormat = selectionFormat == null || selectionFormat.isBlank() ? "SIMPLE" : selectionFormat;
        this.placeMasks = placeMasks == null ? List.of() : List.copyOf(placeMasks);
        this.lineCount = lineCount;
        this.legPoolIds = legPoolIds == null ? Map.of() : Map.copyOf(legPoolIds);
        this.workflowCurrency = workflowCurrency == null || workflowCurrency.isBlank() ? "SGD" : workflowCurrency;
    }

    public static Workflow start(UUID workflowId,
                                 UUID betId,
                                 int totalLegs,
                                 Instant createdAt) {
        return start(workflowId, betId, totalLegs, createdAt, BigDecimal.ZERO, "SGD",
                null, null, "SIMPLE", List.of(), null, Map.of());
    }

    public static Workflow start(UUID workflowId,
                                 UUID betId,
                                 int totalLegs,
                                 Instant createdAt,
                                 BigDecimal initialStakeAmount,
                                 String currency) {
        return start(workflowId, betId, totalLegs, createdAt, initialStakeAmount, currency,
                null, null, "SIMPLE", List.of(), null, Map.of());
    }

    public static Workflow start(UUID workflowId,
                                 UUID betId,
                                 int totalLegs,
                                 Instant createdAt,
                                 BigDecimal initialStakeAmount,
                                 String currency,
                                 String accountId,
                                 String channel,
                                 String selectionFormat,
                                 List<Long> placeMasks,
                                 Integer lineCount,
                                 Map<Integer, String> legPoolIds) {
        Workflow workflow = new Workflow(
                workflowId,
                betId,
                totalLegs,
                WorkflowStatus.IN_PROGRESS,
                createdAt,
                createdAt,
                accountId,
                channel,
                selectionFormat,
                placeMasks,
                lineCount,
                legPoolIds,
                currency
        );
        WorkflowDomainEvent event = new RollBetContinuedEvent(
                UUID.randomUUID(),
                workflowId,
                betId,
                0,
                1,
                sanitizeAmount(initialStakeAmount),
                sanitizeCurrency(currency),
                accountId,
                channel,
                legPoolIds == null ? null : legPoolIds.get(1),
                selectionFormat,
                placeMasks,
                lineCount,
                totalLegs,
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
        return failureReason.isBlank() ? null : failureReason;
    }

    public String accountId() {
        return accountId;
    }

    public String channel() {
        return channel;
    }

    public String selectionFormat() {
        return selectionFormat;
    }

    public List<Long> placeMasks() {
        return placeMasks;
    }

    public Integer lineCount() {
        return lineCount;
    }

    public Map<Integer, String> legPoolIds() {
        return legPoolIds;
    }

    public String workflowCurrency() {
        return workflowCurrency;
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
        if (legNumber > currentLeg + 1) {
            throw new WorkflowLifecycleException("Out-of-order leg settlement for workflow %s: expected leg %d but received %d"
                    .formatted(workflowId, currentLeg + 1, legNumber));
        }
        if (legNumber > totalLegs) {
            throw new WorkflowLifecycleException("Leg number %d exceeds total legs %d".formatted(legNumber, totalLegs));
        }
        Objects.requireNonNull(outcome, "outcome must not be null");
        int previousLeg = currentLeg;
        currentLeg = legNumber;
        updatedAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        boolean shouldComplete = (finalLeg && currentLeg >= totalLegs)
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
        int nextLeg = currentLeg + 1;
        domainEvents.add(new RollBetContinuedEvent(
                UUID.randomUUID(),
                workflowId,
                betId,
                previousLeg,
                nextLeg,
                sanitizeAmount(carryForwardStake),
                workflowCurrency,
                accountId,
                channel,
                legPoolIds.get(nextLeg),
                selectionFormat,
                placeMasks,
                lineCount,
                totalLegs,
                occurredAt
        ));
    }

    public void markFailed(String reason, Instant occurredAt) {
        if (status == WorkflowStatus.COMPLETED) {
            throw new WorkflowLifecycleException("Completed workflow %s cannot fail".formatted(workflowId));
        }
        status = WorkflowStatus.FAILED;
        failureReason = normalizeFailureReason(reason);
        updatedAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        domainEvents.add(new WorkflowFailedEvent(UUID.randomUUID(), workflowId, reason, occurredAt));
    }

    public void retryFromFailure(Instant occurredAt) {
        if (status != WorkflowStatus.FAILED) {
            throw new WorkflowLifecycleException("Workflow %s is not failed and cannot be retried".formatted(workflowId));
        }
        if (currentLeg >= totalLegs) {
            throw new WorkflowLifecycleException("Workflow %s has no remaining leg to retry".formatted(workflowId));
        }
        status = WorkflowStatus.WAITING_NEXT_LEG;
        failureReason = "";
        updatedAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }

    public void manualForward(Instant occurredAt) {
        if (status == WorkflowStatus.COMPLETED) {
            throw new WorkflowLifecycleException("Completed workflow %s cannot be forwarded".formatted(workflowId));
        }
        if (currentLeg >= totalLegs) {
            throw new WorkflowLifecycleException("Workflow %s has no next leg to forward".formatted(workflowId));
        }
        int nextLeg = currentLeg + 1;
        status = WorkflowStatus.WAITING_NEXT_LEG;
        failureReason = "MANUAL_FORWARD";
        updatedAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        domainEvents.add(new RollBetContinuedEvent(
                UUID.randomUUID(),
                workflowId,
                betId,
                currentLeg,
                nextLeg,
                BigDecimal.ZERO,
                workflowCurrency,
                accountId,
                channel,
                legPoolIds.get(nextLeg),
                selectionFormat,
                placeMasks,
                lineCount,
                totalLegs,
                occurredAt
        ));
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
        return restore(workflowId, betId, totalLegs, currentLeg, status, createdAt, updatedAt, failureReason,
                null, null, "SIMPLE", List.of(), null, Map.of(), "SGD");
    }

    public static Workflow restore(UUID workflowId,
                                   UUID betId,
                                   int totalLegs,
                                   int currentLeg,
                                   WorkflowStatus status,
                                   Instant createdAt,
                                   Instant updatedAt,
                                   String failureReason,
                                   String accountId,
                                   String channel,
                                   String selectionFormat,
                                   List<Long> placeMasks,
                                   Integer lineCount,
                                   Map<Integer, String> legPoolIds,
                                   String workflowCurrency) {
        Workflow workflow = new Workflow(
                workflowId,
                betId,
                totalLegs,
                status,
                createdAt,
                updatedAt,
                accountId,
                channel,
                selectionFormat,
                placeMasks,
                lineCount,
                legPoolIds,
                workflowCurrency
        );
        workflow.currentLeg = currentLeg;
        workflow.failureReason = normalizeFailureReason(failureReason);
        return workflow;
    }

    private static String normalizeFailureReason(String reason) {
        return reason == null ? "" : reason;
    }
}
