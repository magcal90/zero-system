package com.zero.orchestrator.dataaccess.workflow.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.orchestrator.dataaccess.workflow.entity.WorkflowEntity;
import com.zero.orchestrator.domain.model.Workflow;
import com.zero.orchestrator.domain.model.WorkflowStatus;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class WorkflowDataAccessMapper {

    private static final TypeReference<List<Long>> PLACE_MASKS_TYPE = new TypeReference<>() { };
    private static final TypeReference<Map<Integer, String>> LEG_POOL_IDS_TYPE = new TypeReference<>() { };

    private final ObjectMapper objectMapper;

    public WorkflowDataAccessMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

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
        entity.setAccountId(workflow.accountId());
        entity.setChannel(workflow.channel());
        entity.setSelectionFormat(workflow.selectionFormat());
        entity.setPlaceMasksJson(writeJson(workflow.placeMasks()));
        entity.setLineCount(workflow.lineCount());
        entity.setLegPoolIdsJson(writeJson(workflow.legPoolIds()));
        entity.setWorkflowCurrency(workflow.workflowCurrency());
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
                entity.getFailureReason(),
                entity.getAccountId(),
                entity.getChannel(),
                entity.getSelectionFormat(),
                readPlaceMasks(entity.getPlaceMasksJson()),
                entity.getLineCount(),
                readLegPoolIds(entity.getLegPoolIdsJson()),
                entity.getWorkflowCurrency()
        );
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize workflow state field", ex);
        }
    }

    private List<Long> readPlaceMasks(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, PLACE_MASKS_TYPE);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to deserialize workflow placeMasks", ex);
        }
    }

    private Map<Integer, String> readLegPoolIds(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, LEG_POOL_IDS_TYPE);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to deserialize workflow legPoolIds", ex);
        }
    }
}
