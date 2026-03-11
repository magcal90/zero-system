package com.zero.settlement.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.events.race.v1.RaceResultCorrected;
import com.zero.settlement.domain.application.service.SettlementProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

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

    private final SettlementProcessingService processingService;
    private final Set<String> processedCorrectionEventIds = ConcurrentHashMap.newKeySet();

    RaceResultCorrectedConsumer(SettlementProcessingService processingService) {
        this.processingService = processingService;
    }

    @KafkaListener(topics = KafkaTopics.EVENT_EVENTS, groupId = "settlement-race-result-corrected")
    public void onMessage(@Payload byte[] payload) {
        try {
            com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.parseFrom(payload);
            String eventType = proto.getMetadata().getEventType();
            if (!SUPPORTED_EVENT_TYPES.contains(eventType)) {
                LOGGER.debug("Ignoring race event {}", eventType);
                return;
            }

            String eventId = proto.getMetadata().getEventId();
            if (!processedCorrectionEventIds.add(eventId)) {
                LOGGER.debug("Duplicate corrected race result ignored eventId={}", eventId);
                return;
            }

            RaceResultCorrected corrected = proto.getPayload().unpack(RaceResultCorrected.class);
            Instant correctedAt = Instant.ofEpochSecond(
                    corrected.getCorrectedAt().getSeconds(),
                    corrected.getCorrectedAt().getNanos()
            );
            processingService.recognizeCorrectedResult(
                    eventId,
                    corrected.getRaceId(),
                    corrected.getPreviousResultVersion(),
                    corrected.getCorrectedResultVersion(),
                    correctedAt
            );
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize corrected race result event", ex);
        }
    }
}
