package com.zero.orchestrator.dataaccess.workflow.mapper;

import com.zero.orchestrator.dataaccess.workflow.entity.WorkflowEntity;
import com.zero.orchestrator.domain.model.Workflow;
import com.zero.orchestrator.domain.model.WorkflowStatus;
import org.springframework.stereotype.Component;

@Component
public class WorkflowDataAccessMapper {

    public WorkflowEntity toEntity(Workflow workflow) {
        WorkflowEntity entity = new WorkflowEntity();
        entity.setWorkflowId(workflow.workflowId());
        entity.setBetId(workflow.betId());
        entity.setTotalLegs(workflow.totalLegs());
        entity.setCurrentLeg(workflow.currentLeg());
        entity.setStatus(workflow.status());
        entity.setCreatedAt(workflow.createdAt());
        entity.setUpdatedAt(workflow.updatedAt());
        entity.setFailureReason(workflow.failureReason());
        return entity;
    }

    public Workflow toDomain(WorkflowEntity entity) {
        return Workflow.restore(
                entity.getWorkflowId(),
                entity.getBetId(),
                entity.getTotalLegs(),
                entity.getCurrentLeg(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getFailureReason()
        );
    }
}
