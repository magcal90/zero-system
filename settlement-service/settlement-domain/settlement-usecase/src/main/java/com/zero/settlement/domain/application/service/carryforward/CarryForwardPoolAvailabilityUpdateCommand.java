package com.zero.settlement.domain.application.service.carryforward;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

public record CarryForwardPoolAvailabilityUpdateCommand(String raceId,
                                                        String poolType,
                                                        PoolAvailability availability,
                                                        Instant sourceUpdatedAt) {

    public CarryForwardPoolAvailabilityUpdateCommand {
        raceId = requireText(raceId, "raceId");
        poolType = requireText(poolType, "poolType").toUpperCase(Locale.ROOT);
        Objects.requireNonNull(availability, "availability");
        Objects.requireNonNull(sourceUpdatedAt, "sourceUpdatedAt");
    }

    public enum PoolAvailability {
        OFFERED,
        UNAVAILABLE
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.trim();
    }
}
