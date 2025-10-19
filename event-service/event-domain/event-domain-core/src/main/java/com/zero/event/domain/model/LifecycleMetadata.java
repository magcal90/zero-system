package com.zero.event.domain.model;

import java.util.Objects;
import java.util.Optional;

/**
 * Metadata propagated alongside lifecycle commands so emitted domain events can
 * retain traceability (correlation / causation identifiers).
 */
public record LifecycleMetadata(String correlationId, String causationId) {

    public LifecycleMetadata {
        // Normalise blank strings to null for easier downstream handling.
        correlationId = normalise(correlationId);
        causationId = normalise(causationId);
    }

    private static String normalise(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static LifecycleMetadata empty() {
        return new LifecycleMetadata(null, null);
    }

    public LifecycleMetadata mergeWith(LifecycleMetadata fallback) {
        Objects.requireNonNull(fallback, "fallback metadata must not be null");
        if (equals(fallback)) {
            return this;
        }
        return new LifecycleMetadata(
                Optional.ofNullable(correlationId).orElse(fallback.correlationId),
                Optional.ofNullable(causationId).orElse(fallback.causationId)
        );
    }
}
