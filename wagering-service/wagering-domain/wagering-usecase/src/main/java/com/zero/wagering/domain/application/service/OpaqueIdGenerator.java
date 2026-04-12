package com.zero.wagering.domain.application.service;

import java.security.SecureRandom;
import java.time.Clock;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Factory and generator for opaque IDs used by wagering request/ticket/bet identifiers.
 */
public final class OpaqueIdGenerator {

    private static final char[] ULID_ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OpaqueIdGenerationMode mode;
    private final Clock clock;

    private OpaqueIdGenerator(OpaqueIdGenerationMode mode, Clock clock) {
        this.mode = mode;
        this.clock = clock;
    }

    public static Supplier<String> uuid() {
        return () -> UUID.randomUUID().toString();
    }

    public static Supplier<String> ulid() {
        return fromStrategy("ULID");
    }

    public static Supplier<String> ulid(Clock clock) {
        return fromStrategy("ULID", clock);
    }

    public static Supplier<String> fromStrategy(String rawMode) {
        return fromStrategy(rawMode, Clock.systemUTC());
    }

    public static Supplier<String> fromStrategy(String rawMode, Clock clock) {
        if (rawMode == null || rawMode.isBlank()) {
            return uuid();
        }
        OpaqueIdGenerationMode mode;
        try {
            mode = OpaqueIdGenerationMode.valueOf(rawMode.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported wagering.id-generation.strategy: " + rawMode, ex);
        }
        OpaqueIdGenerator generator = new OpaqueIdGenerator(mode, clock == null ? Clock.systemUTC() : clock);
        return generator::next;
    }

    private String next() {
        return switch (mode) {
            case UUID -> UUID.randomUUID().toString();
            case ULID -> nextUlid();
        };
    }

    private String nextUlid() {
        long millis = clock.millis();
        byte[] entropy = new byte[10];
        RANDOM.nextBytes(entropy);
        char[] chars = new char[26];

        long time = millis;
        for (int i = 9; i >= 0; i--) {
            chars[i] = ULID_ALPHABET[(int) (time & 31L)];
            time >>>= 5;
        }

        int bitBuffer = 0;
        int bitCount = 0;
        int index = 10;
        for (byte b : entropy) {
            bitBuffer = (bitBuffer << 8) | (b & 0xFF);
            bitCount += 8;
            while (bitCount >= 5 && index < chars.length) {
                bitCount -= 5;
                chars[index++] = ULID_ALPHABET[(bitBuffer >>> bitCount) & 31];
            }
        }
        return new String(chars);
    }
}
