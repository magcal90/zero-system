package com.zero.event.domain.model;

/**
 * Domain-level exception thrown when a pool lifecycle action is invalid.
 */
public class PoolLifecycleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PoolLifecycleException(String message) {
        super(message);
    }
}
