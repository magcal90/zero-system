package com.zero.event.domain.model;

import java.io.Serial;

/**
 * Domain-level exception thrown when a race lifecycle action is invalid.
 */
public class RaceLifecycleException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public RaceLifecycleException(String message) {
        super(message);
    }
}
