package com.zero.common.application.schema;

import java.util.Map;
import java.util.Objects;

/**
 * Dispatches semantic validation to payload-type specific validators.
 */
public class PayloadValidator {

    private final Map<Class<?>, MessageValidator<?>> validators;

    public PayloadValidator() {
        this(Map.of());
    }

    /**
     * Compatibility constructor kept for existing test wiring that still instantiates a resolver.
     */
    @Deprecated
    public PayloadValidator(SchemaRegistryResolver ignoredResolver) {
        this(Map.of());
    }

    public PayloadValidator(Map<Class<?>, MessageValidator<?>> validators) {
        this.validators = Map.copyOf(Objects.requireNonNull(validators, "validators"));
    }

    public <T> void validate(T payload) {
        if (payload == null) {
            throw new ContractViolationException("payload must not be null");
        }

        MessageValidator<T> validator = findValidator(payload);
        if (validator != null) {
            validator.validate(payload);
        }
    }

    @SuppressWarnings("unchecked")
    private <T> MessageValidator<T> findValidator(T payload) {
        Class<?> payloadType = payload.getClass();
        MessageValidator<?> direct = validators.get(payloadType);
        if (direct != null) {
            return (MessageValidator<T>) direct;
        }
        for (Map.Entry<Class<?>, MessageValidator<?>> entry : validators.entrySet()) {
            if (entry.getKey().isAssignableFrom(payloadType)) {
                return (MessageValidator<T>) entry.getValue();
            }
        }
        return null;
    }
}
