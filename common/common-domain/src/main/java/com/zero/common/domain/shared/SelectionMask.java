package com.zero.common.domain.shared;

import java.util.Objects;

/**
 * 64-bit bitmask representing runner selections.
 */
public final class SelectionMask {

    private static final String HEX_PREFIX = "0x";

    private final long value;

    private SelectionMask(long value) {
        if (value < 0) {
            throw new IllegalArgumentException("mask must be an unsigned 64-bit value");
        }
        this.value = value;
    }

    public static SelectionMask empty() {
        return new SelectionMask(0L);
    }

    public static SelectionMask of(long value) {
        return new SelectionMask(value);
    }

    public static SelectionMask fromHex(String hex) {
        Objects.requireNonNull(hex, "hex");
        String normalized = hex.trim();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("hex mask must not be blank");
        }
        if (!normalized.startsWith(HEX_PREFIX)) {
            throw new IllegalArgumentException("hex mask must start with 0x");
        }
        long parsed = Long.parseUnsignedLong(normalized.substring(2), 16);
        return new SelectionMask(parsed);
    }

    public boolean contains(RunnerId runnerId) {
        long bit = 1L << runnerId.zeroBased();
        return (value & bit) != 0;
    }

    public SelectionMask withRunner(RunnerId runnerId) {
        long bit = 1L << runnerId.zeroBased();
        return new SelectionMask(value | bit);
    }

    public SelectionMask withoutRunner(RunnerId runnerId) {
        long bit = 1L << runnerId.zeroBased();
        return new SelectionMask(value & ~bit);
    }

    public int count() {
        return Long.bitCount(value);
    }

    public long toLong() {
        return value;
    }

    public String toHexString() {
        return HEX_PREFIX + Long.toUnsignedString(value, 16);
    }

    @Override
    public String toString() {
        return toHexString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SelectionMask other)) {
            return false;
        }
        return value == other.value;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(value);
    }
}
