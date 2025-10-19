package com.zero.orchestrator.domain.model;

public enum WorkflowStatus {
    PENDING,
    IN_PROGRESS,
    WAITING_NEXT_LEG,
    COMPLETED,
    FAILED
}
