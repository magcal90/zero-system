package com.zero.orchestrator.domain.model;

import java.io.Serial;

public class WorkflowLifecycleException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public WorkflowLifecycleException(String message) {
        super(message);
    }
}
