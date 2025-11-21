package com.zero.common.domain.shared;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Minimal ISO-4217 currency enumeration shared across bounded contexts.
 * Encodes the number of fraction digits so that value objects (e.g. Money)
 * can enforce precision without relying on {@link java.util.Currency} at runtime.
 */
public enum CurrencyCode {
    SGD(2),
    HKD(2),
    USD(2),
    EUR(2),
    GBP(2),
    AUD(2),
    NZD(2),
    JPY(0),
    CNY(2),
    MYR(2),
    INR(2);

    private static final Map<String, CurrencyCode> LOOKUP = new ConcurrentHashMap<>();

    private final int fractionDigits;

    CurrencyCode(int fractionDigits) {
        this.fractionDigits = fractionDigits;
    }

    static {
        for (CurrencyCode code : values()) {
            LOOKUP.put(code.name(), code);
        }
    }

    /**
     * Returns the number of fraction digits expected for this currency.
     */
    public int fractionDigits() {
        return fractionDigits;
    }

    /**
     * Returns the ISO code (upper-case) for this currency.
     */
    public String code() {
        return name();
    }

    /**
     * Parses an ISO code into a {@link CurrencyCode}, ignoring case.
     *
     * @throws IllegalArgumentException when the code is null/blank or unsupported.
     */
    public static CurrencyCode fromCode(String code) {
        Objects.requireNonNull(code, "code");
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("currency code must not be blank");
        }
        CurrencyCode resolved = LOOKUP.get(normalized);
        if (resolved == null) {
            throw new IllegalArgumentException("Unsupported currency code: " + normalized);
        }
        return resolved;
    }

    /**
     * Converts to {@link java.util.Currency}. Useful when integrating with JDK/VAT APIs.
     */
    public java.util.Currency toJavaCurrency() {
        return java.util.Currency.getInstance(name());
    }
}
