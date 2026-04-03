package com.zero.common.application.schema;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class PayloadValidatorTest {

    private PayloadValidator validator;

    @BeforeEach
    void setUp() {
        validator = new PayloadValidator();
    }

    @Test
    void acceptsPayloadWhenNoMessageValidatorRegistered() {
        Assertions.assertThatCode(() -> validator.validate(Map.of("id", "123"))).doesNotThrowAnyException();
    }

    @Test
    void throwsWhenPayloadMissing() {
        assertThatExceptionOfType(ContractViolationException.class).isThrownBy(() -> validator.validate(null));
    }

    @Test
    void dispatchesToTypeSpecificMessageValidator() {
        AtomicBoolean invoked = new AtomicBoolean(false);
        PayloadValidator semanticValidator = new PayloadValidator(Map.of(
                DemoPayload.class,
                (MessageValidator<DemoPayload>) payload -> invoked.set(true)
        ));

        semanticValidator.validate(new DemoPayload("ok"));

        assertThat(invoked.get()).isTrue();
    }

    private record DemoPayload(String id) {
    }
}
