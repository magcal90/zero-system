package com.zero.settlement.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.settlement.domain.application.service.SettlementProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;

@Component
public class BetPlacedConsumer extends KafkaEventConsumer<BetPlacedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(BetPlacedConsumer.class);
    private static final String EVENT_TYPE = "betting.bet.placed.v1";

    private final SettlementProcessingService processingService;
    private final JsonEventEnvelopeReader jsonEnvelopeReader;

    public BetPlacedConsumer(SettlementProcessingService processingService,
                             JsonEventEnvelopeReader jsonEnvelopeReader,
                             EnvelopeValidator envelopeValidator,
                             PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.processingService = processingService;
        this.jsonEnvelopeReader = jsonEnvelopeReader;
    }

    @KafkaListener(topics = KafkaTopics.WAGERING_EVENTS, groupId = "settlement-bet-placed")
    public void onMessage(@Payload String payload) {
        try {
            byte[] jsonBytes = payload.getBytes(StandardCharsets.UTF_8);
            EventEnvelope<BetPlacedData> envelope = jsonEnvelopeReader.fromJson(jsonBytes, BetPlacedData.class);
            if (!EVENT_TYPE.equals(envelope.eventType())) {
                LOGGER.debug("Ignoring bet event {}", envelope.eventType());
                return;
            }
            consume(envelope);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize bet placed event", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<BetPlacedData> envelope) {
        processingService.recordBet(envelope.payload(), envelope.correlationId());
    }
}
