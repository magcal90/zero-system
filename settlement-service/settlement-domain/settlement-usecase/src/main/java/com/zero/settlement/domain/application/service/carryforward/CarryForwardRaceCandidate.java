package com.zero.settlement.domain.application.service.carryforward;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public record CarryForwardRaceCandidate(String raceId,
                                        String meetingId,
                                        String meetingName,
                                        String zone,
                                        int raceNumber,
                                        Instant scheduledStartTime,
                                        CarryForwardRaceStatus raceStatus,
                                        Set<String> availablePoolTypes) {

    public CarryForwardRaceCandidate {
        raceId = requireText(raceId, "raceId");
        meetingId = requireText(meetingId, "meetingId");
        meetingName = requireText(meetingName, "meetingName");
        zone = requireText(zone, "zone").toUpperCase(Locale.ROOT);
        if (raceNumber < 0) {
            throw new IllegalArgumentException("raceNumber must be >= 0");
        }
        Objects.requireNonNull(scheduledStartTime, "scheduledStartTime");
        Objects.requireNonNull(raceStatus, "raceStatus");
        availablePoolTypes = availablePoolTypes == null ? Set.of() : availablePoolTypes.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(poolType -> !poolType.isBlank())
                .map(poolType -> poolType.toUpperCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.trim();
    }
}
