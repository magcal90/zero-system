package com.zero.event.domain.model;

/**
 * Domain-level exception thrown when a race lifecycle action is invalid.
 */
public class RaceLifecycleException extends RuntimeException {
    public RaceLifecycleException(String message) {
        super(message);
    }
}
