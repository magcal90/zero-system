package com.zero.orchestrator.dataaccess.workflow.entity;

import com.zero.orchestrator.domain.model.WorkflowStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "WORKFLOW")
public class WorkflowEntity {

    @Id
    @Column(name = "WORKFLOW_ID", nullable = false)
    private UUID workflowId;

    @Column(name = "BET_ID", nullable = false)
    private UUID betId;

    @Column(name = "TOTAL_LEGS", nullable = false)
    private int totalLegs;

    @Column(name = "CURRENT_LEG", nullable = false)
    private int currentLeg;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", nullable = false)
    private WorkflowStatus status;

    @Column(name = "CREATED_AT", nullable = false)
    private Instant createdAt;

    @Column(name = "UPDATED_AT", nullable = false)
    private Instant updatedAt;

    @Column(name = "FAILURE_REASON")
    private String failureReason;

    @Column(name = "ACCOUNT_ID")
    private String accountId;

    @Column(name = "CHANNEL")
    private String channel;

    @Column(name = "SELECTION_FORMAT")
    private String selectionFormat;

    @Column(name = "PLACE_MASKS_JSON", columnDefinition = "TEXT")
    private String placeMasksJson;

    @Column(name = "LINE_COUNT")
    private Integer lineCount;

    @Column(name = "LEG_POOL_IDS_JSON", columnDefinition = "TEXT")
    private String legPoolIdsJson;

    @Column(name = "WORKFLOW_CURRENCY")
    private String workflowCurrency;

    public UUID getWorkflowId() {
        return workflowId;
    }

    public void setWorkflowId(UUID workflowId) {
        this.workflowId = workflowId;
    }

    public UUID getBetId() {
        return betId;
    }

    public void setBetId(UUID betId) {
        this.betId = betId;
    }

    public int getTotalLegs() {
        return totalLegs;
    }

    public void setTotalLegs(int totalLegs) {
        this.totalLegs = totalLegs;
    }

    public int getCurrentLeg() {
        return currentLeg;
    }

    public void setCurrentLeg(int currentLeg) {
        this.currentLeg = currentLeg;
    }

    public WorkflowStatus getStatus() {
        return status;
    }

    public void setStatus(WorkflowStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }

    public String getAccountId() {
        return accountId;
    }

    public void setAccountId(String accountId) {
        this.accountId = accountId;
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    public String getSelectionFormat() {
        return selectionFormat;
    }

    public void setSelectionFormat(String selectionFormat) {
        this.selectionFormat = selectionFormat;
    }

    public String getPlaceMasksJson() {
        return placeMasksJson;
    }

    public void setPlaceMasksJson(String placeMasksJson) {
        this.placeMasksJson = placeMasksJson;
    }

    public Integer getLineCount() {
        return lineCount;
    }

    public void setLineCount(Integer lineCount) {
        this.lineCount = lineCount;
    }

    public String getLegPoolIdsJson() {
        return legPoolIdsJson;
    }

    public void setLegPoolIdsJson(String legPoolIdsJson) {
        this.legPoolIdsJson = legPoolIdsJson;
    }

    public String getWorkflowCurrency() {
        return workflowCurrency;
    }

    public void setWorkflowCurrency(String workflowCurrency) {
        this.workflowCurrency = workflowCurrency;
    }
}
