package com.zero.settlement.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.pool.PoolActivatedData;
import com.zero.common.domain.events.pool.PoolCancelledData;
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
class CarryForwardRaceSchedulePoolEventConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(CarryForwardRaceSchedulePoolEventConsumer.class);
    private static final Set<String> POOL_ACTIVATED_EVENTS = Set.of(
            "PoolActivated",
            "pool-activated",
            "pool.activated.v1"
    );
    private static final Set<String> POOL_CANCELLED_EVENTS = Set.of(
            "PoolCancelled",
            "pool-cancelled",
            "pool.cancelled.v1"
    );

    private final JsonEventEnvelopeReader jsonEnvelopeReader;
    private final CarryForwardRaceScheduleProjectionUpdater updater;
    private final CarryForwardScheduleEventMapper mapper;

    CarryForwardRaceSchedulePoolEventConsumer(JsonEventEnvelopeReader jsonEnvelopeReader,
                                             CarryForwardRaceScheduleProjectionUpdater updater,
                                             CarryForwardScheduleEventMapper mapper) {
        this.jsonEnvelopeReader = jsonEnvelopeReader;
        this.updater = updater;
        this.mapper = mapper;
    }

    @KafkaListener(topics = KafkaTopics.EVENT_EVENTS, groupId = "settlement-carry-forward-race-schedule-pools")
    public void onEventMessage(@Payload String payload) {
        onMessage(payload);
    }

    @KafkaListener(topics = KafkaTopics.POOL_EVENTS, groupId = "settlement-carry-forward-race-schedule-pools")
    public void onPoolMessage(@Payload String payload) {
        onMessage(payload);
    }

    void onMessage(String payload) {
        byte[] jsonBytes = payload.getBytes(StandardCharsets.UTF_8);
        try {
            String eventType = jsonEnvelopeReader.eventType(jsonBytes);
            if (POOL_ACTIVATED_EVENTS.contains(eventType)) {
                EventEnvelope<PoolActivatedData> envelope = jsonEnvelopeReader.fromJson(jsonBytes, PoolActivatedData.class);
                mapper.fromPoolActivated(envelope.payload()).ifPresent(updater::updatePoolAvailability);
                return;
            }
            if (POOL_CANCELLED_EVENTS.contains(eventType)) {
                EventEnvelope<PoolCancelledData> envelope = jsonEnvelopeReader.fromJson(jsonBytes, PoolCancelledData.class);
                mapper.fromPoolCancelled(envelope.payload()).ifPresent(updater::updatePoolAvailability);
                return;
            }
            LOGGER.debug("Ignoring pool event for carry-forward schedule projection eventType={}", eventType);
        } catch (IOException ex) {
            throw new IllegalArgumentException("Failed to deserialize carry-forward pool schedule event", ex);
        }
    }
}
