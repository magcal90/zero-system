package com.zero.wagering.domain.application.service;

import java.util.Locale;

/**
 * Strategy used when the service needs to mint a new opaque identifier.
 */
public enum OpaqueIdGenerationMode {
    UUID,
    ULID;

    public static OpaqueIdGenerationMode fromConfig(String raw) {
        if (raw == null || raw.isBlank()) {
            return UUID;
        }
        try {
            return OpaqueIdGenerationMode.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return UUID;
        }
    }
}
