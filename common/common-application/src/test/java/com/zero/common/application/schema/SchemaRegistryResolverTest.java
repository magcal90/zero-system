package com.zero.common.application.schema;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SchemaRegistryResolverTest {

    @Test
    void loadsSchemasFromClasspathAndCachesContent() {
        SchemaRegistryResolver resolver = new SchemaRegistryResolver();
        resolver.setBasePath("/docs/schemas/");

        String first = resolver.load("events/example.schema.json");
        String second = resolver.load("events/example.schema.json");

        assertThat(first).contains("ExampleSchema");
        assertThat(second).isSameAs(first);
    }

    @Test
    void payloadValidatorRejectsBlankOrMissingPayload() {
        SchemaRegistryResolver resolver = new SchemaRegistryResolver();
        resolver.setBasePath("/docs/schemas/");
        PayloadValidator validator = new PayloadValidator(resolver);

        validator.validate("events/example.schema.json", "{\"value\":\"ok\"}");

        assertThatThrownBy(() -> validator.validate("events/example.schema.json", ""))
                .isInstanceOf(ContractViolationException.class);
    }

    @Test
    void throwsWhenSchemaMissing() {
        SchemaRegistryResolver resolver = new SchemaRegistryResolver();
        resolver.setBasePath("/docs/schemas/");

        assertThatThrownBy(() -> resolver.load("events/missing.schema.json"))
                .isInstanceOf(ContractViolationException.class);
    }
}
