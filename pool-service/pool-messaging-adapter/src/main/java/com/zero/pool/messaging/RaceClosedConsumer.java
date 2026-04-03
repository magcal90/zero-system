package com.zero.pool.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.race.RaceClosedData;
import com.zero.pool.domain.application.service.PoolLifecycleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * Consumes race closure events to lock pools and publish snapshots.
 */
@Component
public class RaceClosedConsumer extends KafkaEventConsumer<RaceClosedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(RaceClosedConsumer.class);
    private static final Set<String> SUPPORTED_EVENT_TYPES = Set.of("race.closed", "event.race.closed.v1", "race.closed.v1");

    private final PoolLifecycleService lifecycleService;
    private final JsonEventEnvelopeReader jsonEnvelopeReader;

    public RaceClosedConsumer(PoolLifecycleService lifecycleService,
                              JsonEventEnvelopeReader jsonEnvelopeReader,
                              EnvelopeValidator envelopeValidator,
                              PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.lifecycleService = lifecycleService;
        this.jsonEnvelopeReader = jsonEnvelopeReader;
    }

    @KafkaListener(topics = KafkaTopics.EVENT_EVENTS, groupId = "pool-race-closed")
    public void onMessage(@Payload String payload) {
        try {
            byte[] jsonBytes = payload.getBytes(StandardCharsets.UTF_8);
            String eventType = jsonEnvelopeReader.eventType(jsonBytes);
            if (!SUPPORTED_EVENT_TYPES.contains(eventType)) {
                LOGGER.debug("Ignoring race event {}", eventType);
                return;
            }
            EventEnvelope<RaceClosedData> envelope = jsonEnvelopeReader.fromJson(jsonBytes, RaceClosedData.class);
            consume(envelope);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize race closed event", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<RaceClosedData> envelope) {
        lifecycleService.lockPools(envelope.payload());
    }
}
