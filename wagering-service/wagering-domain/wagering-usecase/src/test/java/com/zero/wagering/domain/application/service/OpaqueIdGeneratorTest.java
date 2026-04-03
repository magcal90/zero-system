package com.zero.wagering.domain.application.service;

import org.junit.jupiter.api.Test;

import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class OpaqueIdGeneratorTest {

    @Test
    void uuidStrategyEmitsUuidFormIds() {
        Supplier<String> generator = OpaqueIdGenerator.fromStrategy("UUID");

        String value = generator.get();

        assertThat(value.matches("^[0-9a-fA-F-]{36}$")).isTrue();
    }

    @Test
    void ulidStrategyEmitsCrockfordBase32Ids() {
        Supplier<String> generator = OpaqueIdGenerator.fromStrategy("ULID");

        String first = generator.get();
        String second = generator.get();

        assertThat(first.length()).isEqualTo(26);
        assertThat(first.matches("^[0-9A-HJKMNP-TV-Z]{26}$")).isTrue();
        assertThat(second).isNotEqualTo(first);
    }

    @Test
    void fromStrategyRejectsUnknownValue() {
        IllegalArgumentException ex = assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> OpaqueIdGenerator.fromStrategy("KSUID")).actual();
        assertThat(ex.getMessage().contains("Unsupported wagering.id-generation.strategy")).isTrue();
    }

    @Test
    void nullStrategyFallsBackToUuid() {
        String value = OpaqueIdGenerator.fromStrategy(null).get();
        assertThat(value.length()).isEqualTo(36);
    }
}
