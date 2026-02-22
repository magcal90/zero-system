package com.zero.common.application.schema;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PayloadValidatorTest {

    private PayloadValidator validator;

    @BeforeEach
    void setUp() {
        validator = new PayloadValidator();
    }

    @Test
    void acceptsPayloadWhenNoMessageValidatorRegistered() {
        assertDoesNotThrow(() -> validator.validate(Map.of("id", "123")));
    }

    @Test
    void throwsWhenPayloadMissing() {
        assertThrows(ContractViolationException.class, () -> validator.validate(null));
    }

    @Test
    void dispatchesToTypeSpecificMessageValidator() {
        AtomicBoolean invoked = new AtomicBoolean(false);
        PayloadValidator semanticValidator = new PayloadValidator(Map.of(
                DemoPayload.class,
                (MessageValidator<DemoPayload>) payload -> invoked.set(true)
        ));

        semanticValidator.validate(new DemoPayload("ok"));

        assertTrue(invoked.get());
    }

    private record DemoPayload(String id) {
    }
}
