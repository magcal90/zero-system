package com.zero.settlement.domain.application.service.carryforward;

import java.time.Instant;
import java.util.Optional;

public interface MeetingZoneMapping {

    Optional<String> findZoneForMeeting(String meetingCode, Instant effectiveAt);

    default boolean isSchemeMappedMeeting(String meetingCode, Instant effectiveAt) {
        return findZoneForMeeting(meetingCode, effectiveAt).isPresent();
    }
}
