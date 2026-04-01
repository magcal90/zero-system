package com.zero.common.application.schema;

import com.zero.common.domain.events.EventEnvelope;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class EnvelopeValidatorTest {

    private final EnvelopeValidator validator = new EnvelopeValidator();

    @Test
    void validatesWellFormedEnvelope() {
        EventEnvelope<String> envelope = EventEnvelope.<String>builder(
                        UUID.randomUUID().toString(),
                        "betting.bet.placed.v1",
                        "v1",
                        Instant.parse("2025-01-01T00:00:00Z"),
                        "wagering-service",
                        "{}")
                .correlationId("corr-1")
                .partitionKey("bet-1")
                .schemaRef("https://schemas.zero-project.io/events/betting.bet.placed.v1.json")
                .build();

        Assertions.assertThatCode(() -> validator.validate(envelope)).doesNotThrowAnyException();
    }

    @Test
    void ignoresLegacySchemaRefWhenBlank() {
        EventEnvelope<String> envelope = EventEnvelope.<String>builder(
                        UUID.randomUUID().toString(),
                        "betting.bet.placed.v1",
                        "v1",
                        Instant.parse("2025-01-01T00:00:00Z"),
                        "wagering-service",
                        "{}")
                .correlationId("corr-legacy")
                .schemaRef(" ")
                .build();

        Assertions.assertThatCode(() -> validator.validate(envelope)).doesNotThrowAnyException();
    }

    @Test
    void rejectsInvalidEventType() {
        EventEnvelope<String> envelope = EventEnvelope.<String>builder(
                        UUID.randomUUID().toString(),
                        "INVALID_TYPE",
                        "v1",
                        Instant.parse("2025-01-01T00:00:00Z"),
                        "wagering-service",
                        "{}")
                .correlationId("corr-2")
                .build();

        assertThatExceptionOfType(ContractViolationException.class).isThrownBy(() -> validator.validate(envelope));
    }
}
