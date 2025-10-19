package com.zero.common.domain.shared;

import java.util.Objects;

final class IdentifierUtils {

    private IdentifierUtils() {
    }

    static String normalize(String value, String fieldName) {
        Objects.requireNonNull(value, fieldName + " must not be null");
        String normalized = value.trim();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return normalized;
    }
}
