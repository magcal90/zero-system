package com.zero.common.application.schema;

/**
 * Thrown when an envelope or payload fails schema validation.
 */
public class ContractViolationException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public ContractViolationException(String message) {
        super(message);
    }

    public ContractViolationException(String message, Throwable cause) {
        super(message, cause);
    }
}
