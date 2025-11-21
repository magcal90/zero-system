package com.zero.common.domain.events.race;

import java.time.Instant;
import java.util.Objects;

/**
 * Emitted when a race is abandoned/cancelled prior to settlement.
 */
public record RaceCancelledData(String raceId,
                                String meetingId,
                                Integer raceNumber,
                                String reason,
                                Instant cancelledAt) {

    public RaceCancelledData {
        Objects.requireNonNull(raceId, "raceId");
        Objects.requireNonNull(meetingId, "meetingId");
        Objects.requireNonNull(raceNumber, "raceNumber");
        Objects.requireNonNull(cancelledAt, "cancelledAt");
        reason = reason == null || reason.isBlank() ? "UNKNOWN" : reason.trim();
    }
}
