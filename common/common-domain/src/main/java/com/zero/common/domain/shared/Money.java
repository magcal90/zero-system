package com.zero.common.domain.shared;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Monetary value expressed in minor units (e.g. cents). Immutable and currency aware.
 */
public record Money(long amountMinor, CurrencyCode currency) implements Comparable<Money> {

    public Money {
        Objects.requireNonNull(currency, "currency");
    }

    /**
     * Factory for amounts already expressed in minor units.
     */
    public static Money ofMinor(long amountMinor, CurrencyCode currency) {
        return new Money(amountMinor, currency);
    }

    /**
     * Factory for major-unit inputs (e.g. 12.34 SGD) with strict scale enforcement.
     */
    public static Money ofMajor(BigDecimal amount, CurrencyCode currency) {
        return ofMajor(amount, currency, RoundingMode.UNNECESSARY);
    }

    /**
     * Factory for major-unit inputs (e.g. 12.34 SGD) with controlled rounding.
     */
    public static Money ofMajor(BigDecimal amount,
                                CurrencyCode currency,
                                RoundingMode roundingMode) {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(roundingMode, "roundingMode");
        int scale = currency.fractionDigits();
        BigDecimal scaled = amount.setScale(scale, roundingMode);
        long minorUnits = scaled.unscaledValue().longValueExact();
        return new Money(minorUnits, currency);
    }

    /**
     * Returns a zero-value in the provided currency.
     */
    public static Money zero(CurrencyCode currency) {
        return new Money(0L, currency);
    }

    /**
     * Converts to a {@link BigDecimal} in major units.
     */
    public BigDecimal asBigDecimal() {
        return BigDecimal.valueOf(amountMinor, currency.fractionDigits());
    }

    public boolean isZero() {
        return amountMinor == 0;
    }

    public boolean isNegative() {
        return amountMinor < 0;
    }

    public boolean isPositive() {
        return amountMinor > 0;
    }

    public Money negate() {
        if (amountMinor == Long.MIN_VALUE) {
            throw new ArithmeticException("Overflow negating money value");
        }
        return new Money(-amountMinor, currency);
    }

    public Money add(Money other) {
        ensureSameCurrency(other);
        return new Money(Math.addExact(amountMinor, other.amountMinor), currency);
    }

    public Money subtract(Money other) {
        ensureSameCurrency(other);
        return new Money(Math.subtractExact(amountMinor, other.amountMinor), currency);
    }

    public Money multiply(long multiplier) {
        return new Money(Math.multiplyExact(amountMinor, multiplier), currency);
    }

    public Money multiply(BigDecimal factor, RoundingMode roundingMode) {
        Objects.requireNonNull(factor, "factor");
        Objects.requireNonNull(roundingMode, "roundingMode");
        BigDecimal product = asBigDecimal().multiply(factor);
        return ofMajor(product, currency, roundingMode);
    }

    public Money divide(long divisor, RoundingMode roundingMode) {
        if (divisor == 0) {
            throw new ArithmeticException("Division by zero");
        }
        BigDecimal quotient = asBigDecimal()
                .divide(BigDecimal.valueOf(divisor), currency.fractionDigits(), roundingMode);
        return ofMajor(quotient, currency, RoundingMode.UNNECESSARY);
    }

    public Money apply(Percent percent, RoundingMode roundingMode) {
        Objects.requireNonNull(percent, "percent");
        return percent.applyTo(this, roundingMode);
    }

    @Override
    @SuppressWarnings("NullableProblems")
    public int compareTo(Money other) {
        ensureSameCurrency(other);
        return Long.compare(this.amountMinor, other.amountMinor);
    }

    private void ensureSameCurrency(Money other) {
        Objects.requireNonNull(other, "other");
        if (currency != other.currency) {
            throw new IllegalArgumentException(
                    "Currency mismatch: " + currency.code() + " vs " + other.currency.code()
            );
        }
    }

    // Java
    @Override
    @SuppressWarnings("NullableProblems")
    public String toString() {
        // Debug/log output; not locale-aware
        if (currency == null) {
            return "<Money: null currency " + asBigDecimal().toPlainString() + ">";
        }
        // Use a non-breaking space to avoid line wraps between code and amount
        return currency.code() + "\u00A0" + asBigDecimal().toPlainString();
    }
}
