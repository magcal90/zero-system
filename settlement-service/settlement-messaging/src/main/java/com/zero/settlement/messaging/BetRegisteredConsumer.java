package com.zero.settlement.messaging;

import com.zero.common.application.kafka.KafkaTopics;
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

/**
 * Consumes bet registration events to populate the settlement projection.
 */
@Component
class BetRegisteredConsumer extends KafkaEventConsumer<BetRegisteredData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(BetRegisteredConsumer.class);
    private static final String EVENT_TYPE = "betting.bet.registered.v1";
    private static final String SCHEMA_REFERENCE = "events/betting.bet.registered.v1.json";

    private final SettlementProcessingService processingService;

    BetRegisteredConsumer(SettlementProcessingService processingService,
                          EnvelopeValidator envelopeValidator,
                          PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.processingService = processingService;
    }

    @KafkaListener(topics = KafkaTopics.BET_REGISTERED_EVENTS, groupId = "settlement-bet-registered")
    public void onMessage(@Payload EventEnvelope<BetRegisteredData> envelope) {
        if (!EVENT_TYPE.equals(envelope.eventType())) {
            LOGGER.debug("Ignoring bet registered event {}", envelope.eventType());
            return;
        }
        consume(envelope, SCHEMA_REFERENCE);
    }

    @Override
    protected void handle(EventEnvelope<BetRegisteredData> envelope) {
        processingService.recordRegisteredBet(envelope.payload());
    }
}
