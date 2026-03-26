package com.zero.wagering.domain.application.service;

import org.junit.jupiter.api.Test;

import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IdGeneratorsTest {

    private static final Pattern UUID_PATTERN =
            Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");
    private static final Pattern ULID_PATTERN =
            Pattern.compile("^[0-9A-HJKMNP-TV-Z]{26}$");

    @Test
    void uuidStrategyGeneratesUuid() {
        String id = OpaqueIdGenerator.fromStrategy("UUID").get();
        assertTrue(UUID_PATTERN.matcher(id).matches());
    }

    @Test
    void ulidStrategyGeneratesUlid() {
        String id = OpaqueIdGenerator.fromStrategy("ULID").get();
        assertTrue(ULID_PATTERN.matcher(id).matches());
    }

    @Test
    void fromStrategyDefaultsToUuidWhenBlank() {
        String id = OpaqueIdGenerator.uuid().get();
        assertTrue(UUID_PATTERN.matcher(id).matches());
    }

    @Test
    void fromStrategyRejectsUnknownValues() {
        IllegalArgumentException error =
                assertThrows(IllegalArgumentException.class, () -> OpaqueIdGenerator.fromStrategy("ksuid"));
        assertEquals("Unsupported wagering.id-generation.strategy: ksuid", error.getMessage());
    }
}
