package com.zero.wagering.domain.core;

/**
 * Base runtime exception for wagering domain validation issues.
 */
public class WageringDomainException extends RuntimeException {

    public WageringDomainException(String message) {
        super(message);
    }

    public WageringDomainException(String message, Throwable cause) {
        super(message, cause);
    }
}
