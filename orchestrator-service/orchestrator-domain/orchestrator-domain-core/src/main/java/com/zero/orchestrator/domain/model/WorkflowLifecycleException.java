package com.zero.orchestrator.domain.model;

public class WorkflowLifecycleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public WorkflowLifecycleException(String message) {
        super(message);
    }
}
