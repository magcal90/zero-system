package com.zero.wagering.domain.application.service;

import org.junit.jupiter.api.Test;

import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class IdGeneratorsTest {

    private static final Pattern UUID_PATTERN =
            Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");
    private static final Pattern ULID_PATTERN =
            Pattern.compile("^[0-9A-HJKMNP-TV-Z]{26}$");

    @Test
    void uuidStrategyGeneratesUuid() {
        String id = OpaqueIdGenerator.fromStrategy("UUID").get();
        assertThat(UUID_PATTERN.matcher(id).matches()).isTrue();
    }

    @Test
    void ulidStrategyGeneratesUlid() {
        String id = OpaqueIdGenerator.fromStrategy("ULID").get();
        assertThat(ULID_PATTERN.matcher(id).matches()).isTrue();
    }

    @Test
    void fromStrategyDefaultsToUuidWhenBlank() {
        String id = OpaqueIdGenerator.uuid().get();
        assertThat(UUID_PATTERN.matcher(id).matches()).isTrue();
    }

    @Test
    void fromStrategyRejectsUnknownValues() {
        IllegalArgumentException error =
                assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> OpaqueIdGenerator.fromStrategy("ksuid")).actual();
        assertThat(error.getMessage()).isEqualTo("Unsupported wagering.id-generation.strategy: ksuid");
    }
}
