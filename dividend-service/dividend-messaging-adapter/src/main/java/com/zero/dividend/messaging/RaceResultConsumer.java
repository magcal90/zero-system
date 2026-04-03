package com.zero.dividend.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.race.RaceResultCorrectedData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.dividend.domain.application.service.DividendCalculationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;

@Component
public class RaceResultConsumer extends KafkaEventConsumer<RaceResultPublishedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(RaceResultConsumer.class);
    private static final Set<String> SUPPORTED_EVENT_TYPES = Set.of(
            "RaceResultPublished",
            "race-result-published",
            "race.result.published.v1",
            "race.result.v1"
    );
    private static final Set<String> CORRECTION_EVENT_TYPES = Set.of(
            "race-result-corrected",
            "race.result.corrected.v1"
    );

    private final DividendCalculationService calculationService;
    private final JsonEventEnvelopeReader jsonEnvelopeReader;
    private final Set<String> processedCorrectionEventIds = ConcurrentHashMap.newKeySet();

    public RaceResultConsumer(DividendCalculationService calculationService,
                              JsonEventEnvelopeReader jsonEnvelopeReader,
                              EnvelopeValidator envelopeValidator,
                              PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.calculationService = calculationService;
        this.jsonEnvelopeReader = jsonEnvelopeReader;
    }

    @KafkaListener(topics = KafkaTopics.EVENT_EVENTS, groupId = "dividend-race-results")
    public void onMessage(@Payload String payload) {
        try {
            byte[] jsonBytes = payload.getBytes(StandardCharsets.UTF_8);
            String eventType = jsonEnvelopeReader.eventType(jsonBytes);
            if (CORRECTION_EVENT_TYPES.contains(eventType)) {
                EventEnvelope<RaceResultCorrectedData> corrected = jsonEnvelopeReader.fromJson(jsonBytes, RaceResultCorrectedData.class);
                handleCorrectedResultRecognition(corrected);
                return;
            }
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
        calculationService.handleRaceResult(envelope);
    }

    private void handleCorrectedResultRecognition(EventEnvelope<RaceResultCorrectedData> envelope) {
        try {
            String eventId = envelope.eventId();
            if (!processedCorrectionEventIds.add(eventId)) {
                LOGGER.debug("Duplicate corrected race result event ignored eventId={}", eventId);
                return;
            }
            RaceResultCorrectedData corrected = envelope.payload();
            // RECT-002 bounded activation: recognize corrected inputs but keep downstream correction processing gated.
            LOGGER.info("Recognized corrected race result eventType={} eventId={} raceId={} correctedVersion={} (gated no-op)",
                    envelope.eventType(),
                    eventId,
                    corrected.raceId(),
                    corrected.correctedResultVersion());
        } catch (Exception ex) {
            LOGGER.error("Failed to unpack corrected race result event payload eventType={}", envelope.eventType(), ex);
        }
    }
}
