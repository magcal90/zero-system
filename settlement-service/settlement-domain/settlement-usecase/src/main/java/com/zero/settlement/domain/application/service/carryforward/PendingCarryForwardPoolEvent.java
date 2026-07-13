package com.zero.settlement.domain.application.service.carryforward;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

public record PendingCarryForwardPoolEvent(String raceId,
                                           String poolType,
                                           CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability availability,
                                           Instant sourceOccurredAt) {

    public PendingCarryForwardPoolEvent {
        raceId = requireText(raceId, "raceId");
        poolType = requireText(poolType, "poolType").toUpperCase(Locale.ROOT);
        Objects.requireNonNull(availability, "availability");
        Objects.requireNonNull(sourceOccurredAt, "sourceOccurredAt");
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.trim();
    }
}
