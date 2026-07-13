package com.zero.settlement.messaging;

import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.pool.PoolActivatedData;
import com.zero.common.domain.events.pool.PoolCancelledData;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardPoolAvailabilityUpdateCommand;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardRaceScheduleProjectionUpdater;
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

class CarryForwardRaceSchedulePoolEventConsumerTest {

    private CarryForwardRaceScheduleProjectionUpdater updater;
    private CarryForwardRaceSchedulePoolEventConsumer consumer;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        updater = mock(CarryForwardRaceScheduleProjectionUpdater.class);
        objectMapper = JsonMapper.builder().findAndAddModules().build();
        MeetingZoneMapping mapping = (meetingCode, effectiveAt) -> Optional.of("AUSTRALIA");
        CarryForwardScheduleEventMapper mapper = new CarryForwardScheduleEventMapper(mapping);
        consumer = new CarryForwardRaceSchedulePoolEventConsumer(
                new JsonEventEnvelopeReader(objectMapper),
                updater,
                mapper
        );
    }

    @Test
    void poolActivatedAddsActiveJackpotPoolAlias() throws Exception {
        PoolActivatedData payload = new PoolActivatedData(
                "pool-1",
                "race-1",
                "QTT",
                Instant.parse("2026-07-13T10:00:00Z")
        );

        consumer.onMessage(objectMapper.writeValueAsString(envelope("event-1", "pool.activated.v1", payload, payload.activatedAt())));

        ArgumentCaptor<CarryForwardPoolAvailabilityUpdateCommand> captor =
                ArgumentCaptor.forClass(CarryForwardPoolAvailabilityUpdateCommand.class);
        verify(updater).updatePoolAvailability(captor.capture());
        assertThat(captor.getValue().raceId()).isEqualTo("race-1");
        assertThat(captor.getValue().poolType()).isEqualTo("QUARTET");
        assertThat(captor.getValue().availability())
                .isEqualTo(CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability.OFFERED);
    }

    @Test
    void poolCancelledMarksActiveJackpotPoolUnavailable() throws Exception {
        PoolCancelledData payload = new PoolCancelledData(
                "pool-1",
                "race-1",
                "TRO",
                "WITHDRAWN",
                Instant.parse("2026-07-13T10:05:00Z")
        );

        consumer.onMessage(objectMapper.writeValueAsString(envelope("event-2", "pool.cancelled.v1", payload, payload.cancelledAt())));

        ArgumentCaptor<CarryForwardPoolAvailabilityUpdateCommand> captor =
                ArgumentCaptor.forClass(CarryForwardPoolAvailabilityUpdateCommand.class);
        verify(updater).updatePoolAvailability(captor.capture());
        assertThat(captor.getValue().poolType()).isEqualTo("TRIO");
        assertThat(captor.getValue().availability())
                .isEqualTo(CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability.UNAVAILABLE);
    }

    @Test
    void unknownAndDeferredPoolCodesAreIgnored() throws Exception {
        PoolActivatedData deferred = new PoolActivatedData(
                "pool-1",
                "race-1",
                "QDO",
                Instant.parse("2026-07-13T10:00:00Z")
        );
        PoolActivatedData unknown = new PoolActivatedData(
                "pool-2",
                "race-1",
                "UNKNOWN",
                Instant.parse("2026-07-13T10:01:00Z")
        );

        consumer.onMessage(objectMapper.writeValueAsString(envelope("event-3", "pool.activated.v1", deferred, deferred.activatedAt())));
        consumer.onMessage(objectMapper.writeValueAsString(envelope("event-4", "pool.activated.v1", unknown, unknown.activatedAt())));

        verify(updater, never()).updatePoolAvailability(org.mockito.ArgumentMatchers.any());
    }

    private <T> EventEnvelope<T> envelope(String eventId, String eventType, T payload, Instant occurredAt) {
        return new EventEnvelope<>(eventId, eventType, "v1", occurredAt, "corr-1", "event-service", payload);
    }
}
