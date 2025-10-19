package com.zero.event.domain.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Captures official race placings released by the stewards / operators.
 */
public record RaceResult(String officialOutcome,
                         Instant publishedAt,
                         String sourceSystem,
                         String remarks) {

    public RaceResult {
        Objects.requireNonNull(officialOutcome, "officialOutcome must not be null");
        if (officialOutcome.isBlank()) {
            throw new IllegalArgumentException("officialOutcome must not be blank");
        }
        officialOutcome = officialOutcome.trim();
        publishedAt = Objects.requireNonNull(publishedAt, "publishedAt must not be null");
        sourceSystem = normalise(sourceSystem);
        remarks = normalise(remarks);
    }

    private static String normalise(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
