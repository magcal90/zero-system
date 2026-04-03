package com.zero.common.application.identity;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;

public final class IdentifierCompat {

    private IdentifierCompat() {
    }

    public static UUID parse(String namespace, Object value) {
        Objects.requireNonNull(namespace, "namespace must not be null");
        if (value instanceof UUID uuid) {
            return uuid;
        }
        if (value instanceof CharSequence text) {
            return parse(namespace, text.toString());
        }
        throw new IllegalArgumentException("Identifier for " + namespace + " must be a UUID or string");
    }

    public static UUID parse(String namespace, String raw) {
        Objects.requireNonNull(namespace, "namespace must not be null");
        if (raw == null) {
            throw new IllegalArgumentException("Identifier for " + namespace + " is null");
        }
        String candidate = raw.trim();
        if (candidate.isEmpty()) {
            throw new IllegalArgumentException("Identifier for " + namespace + " is blank");
        }
        try {
            return UUID.fromString(candidate);
        } catch (IllegalArgumentException ignored) {
            return fallback(namespace, candidate);
        }
    }

    public static UUID fallback(String namespace, String seed) {
        Objects.requireNonNull(namespace, "namespace must not be null");
        if (seed == null) {
            throw new IllegalArgumentException("Fallback seed for " + namespace + " is null");
        }
        String normalized = namespace + ":" + seed.trim();
        return UUID.nameUUIDFromBytes(normalized.getBytes(StandardCharsets.UTF_8));
    }
}
