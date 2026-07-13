package com.zero.common.domain.events.dividend;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

/**
 * Event emitted after a dividend declaration produces a carry-forward outcome.
 */
public record CarryForwardDividendDeclaredData(String sourceDividendDeclarationId,
                                               String sourceRaceId,
                                               String poolType,
                                               BigDecimal carryForwardAmount,
                                               Instant declaredAt) {

    public CarryForwardDividendDeclaredData {
        sourceDividendDeclarationId = requireText(sourceDividendDeclarationId, "sourceDividendDeclarationId");
        sourceRaceId = requireText(sourceRaceId, "sourceRaceId");
        poolType = canonicalPoolType(poolType);
        carryForwardAmount = carryForwardAmount == null ? BigDecimal.ZERO : carryForwardAmount;
        Objects.requireNonNull(declaredAt, "declaredAt");
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.trim();
    }

    private static String canonicalPoolType(String value) {
        return switch (requireText(value, "poolType").toUpperCase(Locale.ROOT)) {
            case "TIERCE", "TCE" -> "TIERCE";
            case "TRIO", "TRO", "TRI" -> "TRIO";
            case "QUARTET", "QTT" -> "QUARTET";
            default -> value.trim().toUpperCase(Locale.ROOT);
        };
    }
}
