package com.zero.event.domain.model;

/**
 * Domain-level exception thrown when a pool lifecycle action is invalid.
 */
public class PoolLifecycleException extends RuntimeException {
    public PoolLifecycleException(String message) {
        super(message);
    }
}
