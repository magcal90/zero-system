package com.zero.common.application.schema;

import java.util.Objects;

/**
 * Validates that a payload matches the declared schema reference.
 */
public class PayloadValidator {

    private final SchemaRegistryResolver resolver;

    public PayloadValidator(SchemaRegistryResolver resolver) {
        this.resolver = Objects.requireNonNull(resolver, "resolver");
    }

    public void validate(String schemaReference, Object payload) {
        if (schemaReference == null || schemaReference.isBlank()) {
            return;
        }
        String schema = resolver.load(schemaReference);
        if (schema == null || schema.isBlank()) {
            throw new ContractViolationException("Schema reference could not be resolved: " + schemaReference);
        }
        if (payload == null) {
            throw new ContractViolationException("Payload required for schema " + schemaReference);
        }
        // Future enhancement: plug JSON schema validation. For now, enforce simple structural expectations.
        if (payload instanceof CharSequence sequence && sequence.toString().isBlank()) {
            throw new ContractViolationException("Payload JSON must not be blank for schema " + schemaReference);
        }
    }
}
