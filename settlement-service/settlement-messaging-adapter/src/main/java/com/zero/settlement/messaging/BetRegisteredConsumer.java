package com.zero.settlement.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.settlement.domain.application.service.SettlementProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;

/**
 * Consumes bet registration events to populate the settlement projection.
 */
@Component
class BetRegisteredConsumer extends KafkaEventConsumer<BetRegisteredData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(BetRegisteredConsumer.class);
    private static final String EVENT_TYPE = "betting.bet.registered.v1";

    private final SettlementProcessingService processingService;
    private final JsonEventEnvelopeReader jsonEnvelopeReader;

    BetRegisteredConsumer(SettlementProcessingService processingService,
                          JsonEventEnvelopeReader jsonEnvelopeReader,
                          EnvelopeValidator envelopeValidator,
                          PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.processingService = processingService;
        this.jsonEnvelopeReader = jsonEnvelopeReader;
    }

    @KafkaListener(topics = KafkaTopics.POOL_EVENTS, groupId = "settlement-bet-registered")
    public void onMessage(@Payload String payload) {
        try {
            byte[] jsonBytes = payload.getBytes(StandardCharsets.UTF_8);
            String eventType = jsonEnvelopeReader.eventType(jsonBytes);
            if (!EVENT_TYPE.equals(eventType)) {
                LOGGER.debug("Ignoring bet registered event {}", eventType);
                return;
            }
            EventEnvelope<BetRegisteredData> envelope = jsonEnvelopeReader.fromJson(jsonBytes, BetRegisteredData.class);
            consume(envelope);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize bet registered event", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<BetRegisteredData> envelope) {
        BetRegisteredData payload = envelope.payload();
        if (!hasCanonicalSelection(payload)) {
            LOGGER.error("Ignoring bet registered event with missing canonical selection identity betId={} eventId={}",
                    payload != null ? payload.betId() : null,
                    envelope.eventId());
            return;
        }
        processingService.recordRegisteredBet(payload, envelope.correlationId());
    }

    private boolean hasCanonicalSelection(BetRegisteredData payload) {
        if (payload == null) {
            return false;
        }
        if (payload.selectionKey() != null && !payload.selectionKey().isBlank()) {
            return true;
        }
        return payload.selectionMask1() != 0L
                || payload.selectionMask2() != 0L
                || payload.selectionMask3() != 0L
                || payload.selectionMask4() != 0L;
    }
}
