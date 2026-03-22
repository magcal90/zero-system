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

    public WorkflowService(WorkflowRepository workflowRepository,
                           WorkflowEventPublisher eventPublisher) {
        this.workflowRepository = Objects.requireNonNull(workflowRepository, "workflowRepository must not be null");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher must not be null");
    }

    public Workflow startWorkflow(StartWorkflowCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        Workflow existing = workflowRepository.findById(command.workflowId()).orElse(null);
        if (existing != null) {
            if (!existing.betId().equals(command.betId()) || existing.totalLegs() != command.totalLegs()) {
                throw new WorkflowLifecycleException(
                        "Workflow %s already exists with different roll-bet contract".formatted(command.workflowId()));
            }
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
    }

    public Workflow recordLegSettled(LegSettledCommand command) {
        Workflow workflow = load(command.workflowId());
        if (!workflow.betId().equals(command.betId())) {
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
    }

    public Workflow failWorkflow(FailWorkflowCommand command) {
        Workflow workflow = load(command.workflowId());
        workflow.markFailed(command.reason(), command.occurredAt());
        workflowRepository.save(workflow);
        dispatch(workflow.pullDomainEvents());
        return workflow;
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
        }
    }
}
