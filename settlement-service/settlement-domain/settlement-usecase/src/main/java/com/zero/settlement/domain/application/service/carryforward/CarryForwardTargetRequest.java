package com.zero.settlement.domain.application.service.carryforward;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

public record CarryForwardTargetRequest(String sourceDividendDeclarationId,
                                        String sourceRaceId,
                                        String sourceMeetingId,
                                        String sourceMeetingName,
                                        Instant sourceScheduledStartTime,
                                        int sourceRaceNumber,
                                        String sourceZone,
                                        String poolType,
                                        BigDecimal carryForwardAmount) {

    public CarryForwardTargetRequest {
        sourceDividendDeclarationId = requireText(sourceDividendDeclarationId, "sourceDividendDeclarationId");
        sourceRaceId = requireText(sourceRaceId, "sourceRaceId");
        sourceMeetingId = requireText(sourceMeetingId, "sourceMeetingId");
        sourceMeetingName = requireText(sourceMeetingName, "sourceMeetingName");
        Objects.requireNonNull(sourceScheduledStartTime, "sourceScheduledStartTime");
        if (sourceRaceNumber < 0) {
            throw new IllegalArgumentException("sourceRaceNumber must be >= 0");
        }
        sourceZone = normalizeOptional(sourceZone);
        poolType = requireText(poolType, "poolType").toUpperCase(Locale.ROOT);
        carryForwardAmount = carryForwardAmount == null ? BigDecimal.ZERO : carryForwardAmount;
        if (carryForwardAmount.signum() < 0) {
            throw new IllegalArgumentException("carryForwardAmount must be >= 0");
        }
    }

    public String businessKey() {
        return sourceDividendDeclarationId + ":" + poolType;
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.trim();
    }

    private static String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim().toUpperCase(Locale.ROOT);
    }
}
