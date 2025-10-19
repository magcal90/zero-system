package com.zero.orchestrator.domain.model;

public class WorkflowLifecycleException extends RuntimeException {
    public WorkflowLifecycleException(String message) {
        super(message);
    }
}
