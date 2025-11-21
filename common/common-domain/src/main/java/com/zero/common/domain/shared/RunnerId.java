package com.zero.common.domain.shared;

/**
 * One-based runner identifier (1..64) used across racing and betting payloads.
 */
public record RunnerId(int value) {

    private static final int MIN = 1;
    private static final int MAX = 64;

    public RunnerId {
        if (value < MIN || value > MAX) {
            throw new IllegalArgumentException("runnerId must be between " + MIN + " and " + MAX);
        }
    }

    public int zeroBased() {
        return value - 1;
    }
}
