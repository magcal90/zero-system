package com.zero.settlement.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.race.RaceResultCorrectedData;
import com.zero.settlement.domain.application.service.SettlementProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
class RaceResultCorrectedConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(RaceResultCorrectedConsumer.class);
    private static final Set<String> SUPPORTED_EVENT_TYPES = Set.of(
            "race-result-corrected",
            "race.result.corrected.v1"
    );

    private final JsonEventEnvelopeReader jsonEnvelopeReader;
    private final SettlementProcessingService processingService;
    private final Set<String> processedCorrectionEventIds = ConcurrentHashMap.newKeySet();

    RaceResultCorrectedConsumer(JsonEventEnvelopeReader jsonEnvelopeReader,
                                SettlementProcessingService processingService) {
        this.jsonEnvelopeReader = jsonEnvelopeReader;
        this.processingService = processingService;
    }

    @KafkaListener(topics = KafkaTopics.EVENT_EVENTS, groupId = "settlement-race-result-corrected")
    public void onMessage(@Payload String payload) {
        try {
            byte[] jsonBytes = payload.getBytes(StandardCharsets.UTF_8);
            EventEnvelope<RaceResultCorrectedData> envelope = jsonEnvelopeReader.fromJson(jsonBytes, RaceResultCorrectedData.class);
            if (!SUPPORTED_EVENT_TYPES.contains(envelope.eventType())) {
                LOGGER.debug("Ignoring race event {}", envelope.eventType());
                return;
            }

            String eventId = envelope.eventId();
            if (!processedCorrectionEventIds.add(eventId)) {
                LOGGER.debug("Duplicate corrected race result ignored eventId={}", eventId);
                return;
            }

            RaceResultCorrectedData corrected = envelope.payload();
            Instant correctedAt = corrected.correctedAt();
            processingService.recognizeCorrectedResult(
                    eventId,
                    corrected.raceId(),
                    corrected.previousResultVersion(),
                    corrected.correctedResultVersion(),
                    correctedAt
            );
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize corrected race result event", ex);
        }
    }
}
