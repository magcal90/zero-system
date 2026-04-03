package com.zero.orchestrator.application.api.dto;

import com.zero.orchestrator.domain.model.Workflow;
import com.zero.orchestrator.domain.model.WorkflowStatus;

import java.time.Instant;
import java.util.UUID;

public record WorkflowResponse(UUID workflowId,
                               UUID betId,
                               int totalLegs,
                               int currentLeg,
                               WorkflowStatus status,
                               Instant createdAt,
                               Instant updatedAt,
                               String failureReason) {

    public static WorkflowResponse from(Workflow workflow) {
        return new WorkflowResponse(
                workflow.workflowId(),
                workflow.betId(),
                workflow.totalLegs(),
                workflow.currentLeg(),
                workflow.status(),
                workflow.createdAt(),
                workflow.updatedAt(),
                workflow.failureReason()
        );
    }
}
