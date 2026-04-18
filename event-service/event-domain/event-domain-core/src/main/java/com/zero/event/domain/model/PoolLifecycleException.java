package com.zero.event.domain.model;

import java.io.Serial;

/**
 * Domain-level exception thrown when a pool lifecycle action is invalid.
 */
public class PoolLifecycleException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public PoolLifecycleException(String message) {
        super(message);
    }
}
