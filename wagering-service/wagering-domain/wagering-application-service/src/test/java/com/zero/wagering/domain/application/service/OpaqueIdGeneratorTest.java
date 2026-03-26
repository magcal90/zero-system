package com.zero.wagering.domain.application.service;

import org.junit.jupiter.api.Test;

import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpaqueIdGeneratorTest {

    @Test
    void uuidStrategyEmitsUuidFormIds() {
        Supplier<String> generator = OpaqueIdGenerator.fromStrategy("UUID");

        String value = generator.get();

        assertTrue(value.matches("^[0-9a-fA-F-]{36}$"));
    }

    @Test
    void ulidStrategyEmitsCrockfordBase32Ids() {
        Supplier<String> generator = OpaqueIdGenerator.fromStrategy("ULID");

        String first = generator.get();
        String second = generator.get();

        assertEquals(26, first.length());
        assertTrue(first.matches("^[0-9A-HJKMNP-TV-Z]{26}$"));
        assertNotEquals(first, second);
    }

    @Test
    void fromStrategyRejectsUnknownValue() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> OpaqueIdGenerator.fromStrategy("KSUID")
        );
        assertTrue(ex.getMessage().contains("Unsupported wagering.id-generation.strategy"));
    }

    @Test
    void nullStrategyFallsBackToUuid() {
        String value = OpaqueIdGenerator.fromStrategy(null).get();
        assertEquals(36, value.length());
    }
}
