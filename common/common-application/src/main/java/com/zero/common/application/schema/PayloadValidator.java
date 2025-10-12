package com.zero.common.application.schema;

/**
 * Minimal placeholder validator that ensures a payload is present when a schema reference is provided.
 */
public class PayloadValidator {

    private final SchemaRegistryResolver resolver;

    public PayloadValidator(SchemaRegistryResolver resolver) {
        this.resolver = resolver;
    }

    public void validate(String schemaReference, Object payload) {
        if (schemaReference == null || schemaReference.isBlank()) {
            return;
        }
        resolver.load(schemaReference);
        if (payload == null) {
            throw new ContractViolationException("Payload required for schema " + schemaReference);
        }
    }
}
