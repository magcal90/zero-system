package com.zero.common.domain.shared;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Percentage value stored in basis points (1/100 of a percent) for precision.
 */
public record Percent(int basisPoints) {

    private static final BigDecimal BASIS_POINT_SCALE = BigDecimal.valueOf(10_000L);

    public Percent {
        if (basisPoints < 0) {
            throw new IllegalArgumentException("basisPoints must be >= 0");
        }
    }

    /**
     * Creates a {@link Percent} from a percentage value (e.g. 18.5 => 18.5%).
     */
    public static Percent ofPercentage(BigDecimal percentage) {
        Objects.requireNonNull(percentage, "percentage");
        BigDecimal bp = percentage.multiply(BigDecimal.valueOf(100));
        return ofBasisPoints(bp.setScale(0, RoundingMode.HALF_UP).intValueExact());
    }

    /**
     * Creates a {@link Percent} from a fractional value (0.0 - 1.0).
     */
    public static Percent ofFraction(BigDecimal fraction) {
        Objects.requireNonNull(fraction, "fraction");
        if (fraction.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("fraction must be >= 0");
        }
        BigDecimal bp = fraction.multiply(BASIS_POINT_SCALE);
        return ofBasisPoints(bp.setScale(0, RoundingMode.HALF_UP).intValueExact());
    }

    /**
     * Creates a {@link Percent} using raw basis points.
     */
    public static Percent ofBasisPoints(int basisPoints) {
        return new Percent(basisPoints);
    }

    /**
     * Returns the fractional representation (0.0 - 1.0).
     */
    public BigDecimal asFraction() {
        return BigDecimal.valueOf(basisPoints, 4);
    }

    /**
     * Applies this percentage to a {@link Money} amount.
     */
    Money applyTo(Money amount, RoundingMode roundingMode) {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(roundingMode, "roundingMode");
        BigDecimal product = amount.asBigDecimal().multiply(asFraction());
        return Money.ofMajor(product, amount.currency(), roundingMode);
    }
}
