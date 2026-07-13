package com.zero.settlement.messaging;

import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.race.RaceCancelledData;
import com.zero.common.domain.events.race.RaceCreatedData;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardRaceScheduleProjectionUpdater;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardRaceScheduleUpdateCommand;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardRaceStatus;
import com.zero.settlement.domain.application.service.carryforward.MeetingZoneMapping;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class CarryForwardRaceScheduleRaceEventConsumerTest {

    private CarryForwardRaceScheduleProjectionUpdater updater;
    private CarryForwardRaceScheduleRaceEventConsumer consumer;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        updater = mock(CarryForwardRaceScheduleProjectionUpdater.class);
        objectMapper = JsonMapper.builder().findAndAddModules().build();
        MeetingZoneMapping mapping = (meetingCode, effectiveAt) -> Optional.of("AUSTRALIA");
        CarryForwardScheduleEventMapper mapper = new CarryForwardScheduleEventMapper(mapping);
        consumer = new CarryForwardRaceScheduleRaceEventConsumer(
                new JsonEventEnvelopeReader(objectMapper),
                updater,
                mapper
        );
    }

    @Test
    void raceCreatedEventUpdatesCarryForwardScheduleProjection() throws Exception {
        RaceCreatedData payload = new RaceCreatedData(
                "race-1",
                "meeting-1",
                1,
                Instant.parse("2026-07-13T11:00:00Z"),
                "PERTH",
                "Perth",
                Instant.parse("2026-07-13T10:00:00Z")
        );

        consumer.onMessage(objectMapper.writeValueAsString(envelope("event-1", "race.created.v1", payload, payload.createdAt())));

        ArgumentCaptor<CarryForwardRaceScheduleUpdateCommand> captor =
                ArgumentCaptor.forClass(CarryForwardRaceScheduleUpdateCommand.class);
        verify(updater).upsertRace(captor.capture());
        assertThat(captor.getValue().raceId()).isEqualTo("race-1");
        assertThat(captor.getValue().meetingCode()).isEqualTo("PERTH");
        assertThat(captor.getValue().zone()).isEqualTo("AUSTRALIA");
        assertThat(captor.getValue().raceStatus()).isEqualTo(CarryForwardRaceStatus.SCHEDULED);
    }

    @Test
    void raceCancelledEventMarksProjectionUnavailable() throws Exception {
        RaceCancelledData payload = new RaceCancelledData(
                "race-1",
                "meeting-1",
                1,
                "ABANDONED",
                Instant.parse("2026-07-13T10:05:00Z")
        );

        consumer.onMessage(objectMapper.writeValueAsString(envelope("event-2", "race.abandoned.v1", payload, payload.cancelledAt())));

        verify(updater).updateRaceStatus("race-1", CarryForwardRaceStatus.CANCELLED, payload.cancelledAt());
    }

    @Test
    void raceCreatedWithoutMeetingZoneMappingDoesNotUpdateProjection() throws Exception {
        MeetingZoneMapping emptyMapping = (meetingCode, effectiveAt) -> Optional.empty();
        consumer = new CarryForwardRaceScheduleRaceEventConsumer(
                new JsonEventEnvelopeReader(objectMapper),
                updater,
                new CarryForwardScheduleEventMapper(emptyMapping)
        );
        RaceCreatedData payload = new RaceCreatedData(
                "race-1",
                "meeting-1",
                1,
                Instant.parse("2026-07-13T11:00:00Z"),
                "UNKNOWN",
                null,
                Instant.parse("2026-07-13T10:00:00Z")
        );

        consumer.onMessage(objectMapper.writeValueAsString(envelope("event-3", "race.created.v1", payload, payload.createdAt())));

        verify(updater, never()).upsertRace(org.mockito.ArgumentMatchers.any());
    }

    private <T> EventEnvelope<T> envelope(String eventId, String eventType, T payload, Instant occurredAt) {
        return new EventEnvelope<>(eventId, eventType, "v1", occurredAt, "corr-1", "event-service", payload);
    }
}
