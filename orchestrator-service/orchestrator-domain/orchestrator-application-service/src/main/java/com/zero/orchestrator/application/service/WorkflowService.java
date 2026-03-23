package com.zero.orchestrator.application.service;

import com.zero.orchestrator.application.port.in.command.FailWorkflowCommand;
import com.zero.orchestrator.application.port.in.command.LegSettledCommand;
import com.zero.orchestrator.application.port.in.command.StartWorkflowCommand;
import com.zero.orchestrator.application.port.out.WorkflowEventPublisher;
import com.zero.orchestrator.domain.event.WorkflowDomainEvent;
import com.zero.orchestrator.domain.model.Workflow;
import com.zero.orchestrator.domain.model.WorkflowLifecycleException;
import com.zero.orchestrator.domain.model.WorkflowStatus;
import com.zero.orchestrator.domain.spi.WorkflowRepository;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class WorkflowService {

    private final WorkflowRepository workflowRepository;
    private final WorkflowEventPublisher eventPublisher;
    private final WorkflowMetricsRecorder metricsRecorder;

    public WorkflowService(WorkflowRepository workflowRepository,
                           WorkflowEventPublisher eventPublisher) {
        this(workflowRepository, eventPublisher, WorkflowMetricsRecorder.NOOP);
    }

    public WorkflowService(WorkflowRepository workflowRepository,
                           WorkflowEventPublisher eventPublisher,
                           WorkflowMetricsRecorder metricsRecorder) {
        this.workflowRepository = Objects.requireNonNull(workflowRepository, "workflowRepository must not be null");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher must not be null");
        this.metricsRecorder = Objects.requireNonNull(metricsRecorder, "metricsRecorder must not be null");
    }

    public Workflow startWorkflow(StartWorkflowCommand command) {
        long startedAt = System.nanoTime();
        String outcome = "success";
        String reason = "NONE";
        Objects.requireNonNull(command, "command must not be null");
        try {
            Workflow existing = workflowRepository.findById(command.workflowId()).orElse(null);
            if (existing != null) {
                if (!existing.betId().equals(command.betId()) || existing.totalLegs() != command.totalLegs()) {
                    outcome = "failure";
                    reason = "contract_mismatch";
                    throw new WorkflowLifecycleException(
                            "Workflow %s already exists with different roll-bet contract".formatted(command.workflowId()));
                }
                outcome = "duplicate";
                reason = "already_exists";
                return existing;
            }
            Workflow workflow = Workflow.start(
                    command.workflowId(),
                    command.betId(),
                    command.totalLegs(),
                    command.occurredAt(),
                    command.initialStakeAmount(),
                    command.currency(),
                    command.accountId(),
                    command.channel(),
                    command.selectionFormat(),
                    command.placeMasks(),
                    command.lineCount(),
                    command.legPoolIds()
            );
            workflowRepository.save(workflow);
            dispatch(workflow.pullDomainEvents());
            return workflow;
        } catch (RuntimeException ex) {
            if (!"contract_mismatch".equals(reason)) {
                outcome = "failure";
                reason = ex.getClass().getSimpleName();
            }
            throw ex;
        } finally {
            metricsRecorder.recordCommand("start_workflow", outcome, reason, System.nanoTime() - startedAt);
        }
    }

    public Workflow recordLegSettled(LegSettledCommand command) {
        long startedAt = System.nanoTime();
        String outcome = "success";
        String reason = "NONE";
        try {
            Workflow workflow = load(command.workflowId());
            if (!workflow.betId().equals(command.betId())) {
                outcome = "failure";
                reason = "bet_mismatch";
                throw new WorkflowLifecycleException("Bet mismatch for workflow %s".formatted(command.workflowId()));
            }
            workflow.recordLegSettled(
                    command.legNumber(),
                    command.outcome(),
                    command.finalLeg(),
                    command.occurredAt(),
                    command.carryForwardStake(),
                    command.finalPayoutAmount(),
                    command.currency()
            );
            workflowRepository.save(workflow);
            dispatch(workflow.pullDomainEvents());
            return workflow;
        } catch (RuntimeException ex) {
            if (!"bet_mismatch".equals(reason)) {
                outcome = "failure";
                reason = ex.getClass().getSimpleName();
            }
            throw ex;
        } finally {
            metricsRecorder.recordCommand("record_leg_settled", outcome, reason, System.nanoTime() - startedAt);
        }
    }

    public Workflow failWorkflow(FailWorkflowCommand command) {
        long startedAt = System.nanoTime();
        String outcome = "success";
        String reason = "NONE";
        try {
            Workflow workflow = load(command.workflowId());
            workflow.markFailed(command.reason(), command.occurredAt());
            workflowRepository.save(workflow);
            dispatch(workflow.pullDomainEvents());
            return workflow;
        } catch (RuntimeException ex) {
            outcome = "failure";
            reason = ex.getClass().getSimpleName();
            throw ex;
        } finally {
            metricsRecorder.recordCommand("fail_workflow", outcome, reason, System.nanoTime() - startedAt);
        }
    }

    public List<Workflow> listByStatus(WorkflowStatus status) {
        return workflowRepository.findByStatus(status);
    }

    public Workflow getWorkflow(UUID workflowId) {
        return load(workflowId);
    }

    private Workflow load(UUID workflowId) {
        return workflowRepository.findById(workflowId)
                .orElseThrow(() -> new WorkflowLifecycleException("Workflow %s not found".formatted(workflowId)));
    }

    private void dispatch(List<WorkflowDomainEvent> events) {
        if (!events.isEmpty()) {
            eventPublisher.publishAll(events);
            events.forEach(event -> metricsRecorder.recordPublishedEvent(event.getClass().getSimpleName()));
        }
    }
}
