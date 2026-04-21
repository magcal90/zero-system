package com.zero.common.application.schema;

import java.io.Serial;

/**
 * Thrown when an envelope or payload fails schema validation.
 */
public class ContractViolationException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public ContractViolationException(String message) {
        super(message);
    }

    public ContractViolationException(String message, Throwable cause) {
        super(message, cause);
    }
}
