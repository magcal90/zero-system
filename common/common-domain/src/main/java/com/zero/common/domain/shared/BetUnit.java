package com.zero.common.domain.shared;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Represents the smallest staking denomination (e.g. 1 with scale=2 = $0.01).
 * Integer-based for precision, no floating point usage.
 */
public final class BetUnit implements Comparable<BetUnit> {

    private final long value;
    private final int scale;

    public static final BetUnit ZERO = new BetUnit(0, 2); // Default scale 2 (0.00)
    public static final BetUnit ONE  = new BetUnit(1, 2); // Default scale 2 (0.01)

    private BetUnit(long value, int scale) {
        if (scale < 0 || scale > 9) {
            throw new IllegalArgumentException("Scale must be between 0 and 9");
        }
        this.value = value;
        this.scale = scale;
    }

    public static BetUnit of(long value, int scale) {
        return new BetUnit(value, scale);
    }

    public static BetUnit of(BigDecimal amount) {
        return new BetUnit(amount.unscaledValue().longValue(), amount.scale());
    }

    public BigDecimal toBigDecimal() {
        return BigDecimal.valueOf(value, scale);
    }

    public BetUnit multiply(int factor) {
        return new BetUnit(this.value * factor, this.scale);
    }

    public BetUnit add(BetUnit other) {
        ensureSameScale(other);
        return new BetUnit(this.value + other.value, this.scale);
    }

    public BetUnit subtract(BetUnit other) {
        ensureSameScale(other);
        return new BetUnit(this.value - other.value, this.scale);
    }

    public boolean isZero() {
        return value == 0;
    }

    private void ensureSameScale(BetUnit other) {
        if (this.scale != other.scale) {
            throw new IllegalArgumentException("BetUnit scale mismatch: "
                    + this.scale + " vs " + other.scale);
        }
    }

    public long getValue() {
        return value;
    }

    public int getScale() {
        return scale;
    }

    @Override
    @SuppressWarnings("NullableProblems")
    public int compareTo(BetUnit other) {
        ensureSameScale(other);
        return Long.compare(this.value, other.value);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BetUnit)) return false;
        BetUnit betUnit = (BetUnit) o;
        return value == betUnit.value && scale == betUnit.scale;
    }

    @Override
    public int hashCode() {
        return Objects.hash(value, scale);
    }

    @Override
    @SuppressWarnings("NullableProblems")
    public String toString() {
        return toBigDecimal().toPlainString();
    }
}
