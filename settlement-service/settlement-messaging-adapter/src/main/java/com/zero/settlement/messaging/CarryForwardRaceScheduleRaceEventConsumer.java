package com.zero.settlement.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.race.RaceCancelledData;
import com.zero.common.domain.events.race.RaceClosedData;
import com.zero.common.domain.events.race.RaceCreatedData;
import com.zero.common.domain.events.race.RaceOpenedData;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardRaceScheduleProjectionUpdater;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

@Component
class CarryForwardRaceScheduleRaceEventConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(CarryForwardRaceScheduleRaceEventConsumer.class);
    private static final Set<String> RACE_CREATED_EVENTS = Set.of("RaceCreated", "race-created", "race.created.v1");
    private static final Set<String> RACE_OPENED_EVENTS = Set.of("RaceOpened", "race-opened", "race.opened.v1");
    private static final Set<String> RACE_CLOSED_EVENTS = Set.of("RaceClosed", "race-closed", "race.closed.v1");
    private static final Set<String> RACE_CANCELLED_EVENTS = Set.of(
            "RaceCancelled",
            "race-cancelled",
            "race.cancelled.v1",
            "race.abandoned.v1"
    );

    private final JsonEventEnvelopeReader jsonEnvelopeReader;
    private final CarryForwardRaceScheduleProjectionUpdater updater;
    private final CarryForwardScheduleEventMapper mapper;

    CarryForwardRaceScheduleRaceEventConsumer(JsonEventEnvelopeReader jsonEnvelopeReader,
                                             CarryForwardRaceScheduleProjectionUpdater updater,
                                             CarryForwardScheduleEventMapper mapper) {
        this.jsonEnvelopeReader = jsonEnvelopeReader;
        this.updater = updater;
        this.mapper = mapper;
    }

    @KafkaListener(topics = KafkaTopics.EVENT_EVENTS, groupId = "settlement-carry-forward-race-schedule")
    public void onMessage(@Payload String payload) {
        byte[] jsonBytes = payload.getBytes(StandardCharsets.UTF_8);
        try {
            String eventType = jsonEnvelopeReader.eventType(jsonBytes);
            if (RACE_CREATED_EVENTS.contains(eventType)) {
                EventEnvelope<RaceCreatedData> envelope = jsonEnvelopeReader.fromJson(jsonBytes, RaceCreatedData.class);
                mapper.fromRaceCreated(envelope.payload()).ifPresent(updater::upsertRace);
                return;
            }
            if (RACE_OPENED_EVENTS.contains(eventType)) {
                EventEnvelope<RaceOpenedData> envelope = jsonEnvelopeReader.fromJson(jsonBytes, RaceOpenedData.class);
                CarryForwardScheduleEventMapper.RaceStatusUpdate update = mapper.fromRaceOpened(envelope.payload());
                updater.updateRaceStatus(update.raceId(), update.status(), update.sourceUpdatedAt());
                return;
            }
            if (RACE_CLOSED_EVENTS.contains(eventType)) {
                EventEnvelope<RaceClosedData> envelope = jsonEnvelopeReader.fromJson(jsonBytes, RaceClosedData.class);
                CarryForwardScheduleEventMapper.RaceStatusUpdate update = mapper.fromRaceClosed(envelope.payload());
                updater.updateRaceStatus(update.raceId(), update.status(), update.sourceUpdatedAt());
                return;
            }
            if (RACE_CANCELLED_EVENTS.contains(eventType)) {
                EventEnvelope<RaceCancelledData> envelope = jsonEnvelopeReader.fromJson(jsonBytes, RaceCancelledData.class);
                CarryForwardScheduleEventMapper.RaceStatusUpdate update = mapper.fromRaceCancelled(envelope.payload());
                updater.updateRaceStatus(update.raceId(), update.status(), update.sourceUpdatedAt());
                return;
            }
            LOGGER.debug("Ignoring race event for carry-forward schedule projection eventType={}", eventType);
        } catch (IOException ex) {
            throw new IllegalArgumentException("Failed to deserialize carry-forward race schedule event", ex);
        }
    }
}
