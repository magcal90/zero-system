package com.zero.common.domain.shared;

/**
 * Identifier for race instances.
 */
public record RaceId(String value) {

    public RaceId {
        value = IdentifierUtils.normalize(value, "raceId");
    }

    @Override
    @SuppressWarnings("NullableProblems")
    public String toString() {
        return value;
    }
}
