package com.zero.settlement.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.settlement.domain.application.service.ResultingCoordinationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Set;

@Component
class RaceResultPublishedConsumer extends KafkaEventConsumer<RaceResultPublishedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(RaceResultPublishedConsumer.class);
    private static final Set<String> SUPPORTED_EVENT_TYPES = Set.of(
            "RaceResultPublished",
            "race-result-published",
            "race.result.published.v1",
            "race.result.v1"
    );

    private final ResultingCoordinationService coordinationService;
    private final JsonEventEnvelopeReader jsonEnvelopeReader;

    RaceResultPublishedConsumer(ResultingCoordinationService coordinationService,
                                JsonEventEnvelopeReader jsonEnvelopeReader,
                                EnvelopeValidator envelopeValidator,
                                PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.coordinationService = coordinationService;
        this.jsonEnvelopeReader = jsonEnvelopeReader;
    }

    @KafkaListener(topics = KafkaTopics.EVENT_EVENTS, groupId = "settlement-resulting-race-results")
    public void onMessage(@Payload String payload) {
        try {
            byte[] jsonBytes = payload.getBytes(StandardCharsets.UTF_8);
            String eventType = jsonEnvelopeReader.eventType(jsonBytes);
            if (!SUPPORTED_EVENT_TYPES.contains(eventType)) {
                LOGGER.debug("Ignoring race event {}", eventType);
                return;
            }
            EventEnvelope<RaceResultPublishedData> envelope = jsonEnvelopeReader.fromJson(jsonBytes, RaceResultPublishedData.class);
            consume(envelope);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize race result event", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<RaceResultPublishedData> envelope) {
        coordinationService.storeRaceResult(envelope.payload());
    }
}
