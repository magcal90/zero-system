package com.zero.common.application.schema;

/**
 * Semantic validator for a specific payload type.
 *
 * @param <T> payload type
 */
@FunctionalInterface
public interface MessageValidator<T> {
    void validate(T payload);
}
