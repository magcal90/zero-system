package com.zero.settlement.messaging;

import com.zero.common.domain.events.pool.PoolActivatedData;
import com.zero.common.domain.events.pool.PoolCancelledData;
import com.zero.common.domain.events.race.RaceCancelledData;
import com.zero.common.domain.events.race.RaceClosedData;
import com.zero.common.domain.events.race.RaceCreatedData;
import com.zero.common.domain.events.race.RaceOpenedData;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardPoolAvailabilityUpdateCommand;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardRaceScheduleUpdateCommand;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardRaceStatus;
import com.zero.settlement.domain.application.service.carryforward.MeetingZoneMapping;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Component
class CarryForwardScheduleEventMapper {

    private static final Logger LOGGER = LoggerFactory.getLogger(CarryForwardScheduleEventMapper.class);

    private final MeetingZoneMapping meetingZoneMapping;

    CarryForwardScheduleEventMapper(MeetingZoneMapping meetingZoneMapping) {
        this.meetingZoneMapping = meetingZoneMapping;
    }

    Optional<CarryForwardRaceScheduleUpdateCommand> fromRaceCreated(RaceCreatedData payload) {
        String meetingCode = meetingCode(payload.meetingName(), payload.venue(), payload.meetingId());
        Optional<String> zone = meetingZoneMapping.findZoneForMeeting(meetingCode, payload.scheduledStart());
        if (zone.isEmpty()) {
            LOGGER.warn("Carry-forward race schedule projection skipped: no meeting-zone mapping for meetingCode={}", meetingCode);
            return Optional.empty();
        }
        return Optional.of(new CarryForwardRaceScheduleUpdateCommand(
                payload.raceId(),
                payload.meetingId(),
                meetingCode,
                zone.get(),
                payload.raceNumber(),
                payload.scheduledStart(),
                CarryForwardRaceStatus.SCHEDULED,
                payload.createdAt()
        ));
    }

    RaceStatusUpdate fromRaceOpened(RaceOpenedData payload) {
        return new RaceStatusUpdate(payload.raceId(), CarryForwardRaceStatus.OPEN, payload.openedAt());
    }

    RaceStatusUpdate fromRaceClosed(RaceClosedData payload) {
        return new RaceStatusUpdate(payload.raceId(), CarryForwardRaceStatus.COMPLETED, payload.closedAt());
    }

    RaceStatusUpdate fromRaceCancelled(RaceCancelledData payload) {
        return new RaceStatusUpdate(payload.raceId(), CarryForwardRaceStatus.CANCELLED, payload.cancelledAt());
    }

    Optional<CarryForwardPoolAvailabilityUpdateCommand> fromPoolActivated(PoolActivatedData payload) {
        return canonicalPoolType(payload.poolCode())
                .map(poolType -> new CarryForwardPoolAvailabilityUpdateCommand(
                        payload.raceId(),
                        poolType,
                        CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability.OFFERED,
                        payload.activatedAt()
                ));
    }

    Optional<CarryForwardPoolAvailabilityUpdateCommand> fromPoolCancelled(PoolCancelledData payload) {
        return canonicalPoolType(payload.poolCode())
                .map(poolType -> new CarryForwardPoolAvailabilityUpdateCommand(
                        payload.raceId(),
                        poolType,
                        CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability.UNAVAILABLE,
                        payload.cancelledAt()
                ));
    }

    Optional<String> canonicalPoolType(String poolCode) {
        if (poolCode == null || poolCode.isBlank()) {
            return Optional.empty();
        }
        return switch (poolCode.trim().toUpperCase(Locale.ROOT)) {
            case "TIERCE", "TCE" -> Optional.of("TIERCE");
            case "TRIO", "TRO", "TRI" -> Optional.of("TRIO");
            case "QUARTET", "QTT" -> Optional.of("QUARTET");
            case "QUADRO", "QDO", "DOUBLE_TRIO", "DTR", "TRIPLE_TRIO", "TTR" -> Optional.empty();
            default -> Optional.empty();
        };
    }

    private String meetingCode(String meetingName, String venue, String meetingId) {
        if (meetingName != null && !meetingName.isBlank()) {
            return meetingName.trim();
        }
        if (venue != null && !venue.isBlank()) {
            return venue.trim();
        }
        return meetingId.trim();
    }

    record RaceStatusUpdate(String raceId, CarryForwardRaceStatus status, Instant sourceUpdatedAt) {
    }
}
