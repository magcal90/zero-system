package com.zero.settlement.domain.application.service.carryforward;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

public record CarryForwardRaceScheduleUpdateCommand(String raceId,
                                                    String meetingId,
                                                    String meetingCode,
                                                    String zone,
                                                    int raceNumber,
                                                    Instant scheduledStartTime,
                                                    CarryForwardRaceStatus raceStatus,
                                                    Instant sourceUpdatedAt) {

    public CarryForwardRaceScheduleUpdateCommand {
        raceId = requireText(raceId, "raceId");
        meetingId = requireText(meetingId, "meetingId");
        meetingCode = requireText(meetingCode, "meetingCode");
        zone = requireText(zone, "zone").toUpperCase(Locale.ROOT);
        if (raceNumber < 0) {
            throw new IllegalArgumentException("raceNumber must be >= 0");
        }
        Objects.requireNonNull(scheduledStartTime, "scheduledStartTime");
        Objects.requireNonNull(raceStatus, "raceStatus");
        Objects.requireNonNull(sourceUpdatedAt, "sourceUpdatedAt");
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.trim();
    }
}
