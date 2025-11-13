package com.zero.common.application.schema;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PayloadValidatorTest {

    private PayloadValidator validator;

    @BeforeEach
    void setUp() {
        SchemaRegistryResolver resolver = new SchemaRegistryResolver();
        resolver.setBasePath("/schemas/");
        validator = new PayloadValidator(resolver);
    }

    @Test
    void validatesPayloadWhenSchemaExists() {
        assertDoesNotThrow(() -> validator.validate("test.schema.json", Map.of("id", "123")));
    }

    @Test
    void throwsWhenPayloadMissing() {
        assertThrows(ContractViolationException.class, () -> validator.validate("test.schema.json", null));
    }

    @Test
    void throwsWhenSchemaMissing() {
        assertThrows(ContractViolationException.class, () -> validator.validate("unknown.schema.json", Map.of()));
    }
}
