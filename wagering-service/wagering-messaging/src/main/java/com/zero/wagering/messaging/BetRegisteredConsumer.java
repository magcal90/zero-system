package com.zero.wagering.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.wagering.domain.application.service.PlaceBetApplicationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Consumes bet registration confirmations from the pool service and finalises wagering tickets.
 */
@Component
class BetRegisteredConsumer extends KafkaEventConsumer<BetRegisteredData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(BetRegisteredConsumer.class);
    private static final String EVENT_TYPE = "betting.bet.registered.v1";
    private static final String SCHEMA_REFERENCE = "events/betting.bet.registered.v1.json";

    private final PlaceBetApplicationService placeBetApplicationService;

    BetRegisteredConsumer(PlaceBetApplicationService placeBetApplicationService,
                          EnvelopeValidator envelopeValidator,
                          PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.placeBetApplicationService = placeBetApplicationService;
    }

    @KafkaListener(topics = KafkaTopics.BET_REGISTERED_EVENTS, groupId = "wagering-bet-registered")
    public void onMessage(@Payload EventEnvelope<BetRegisteredData> envelope) {
        if (!EVENT_TYPE.equals(envelope.eventType())) {
            LOGGER.debug("Ignoring bet event type {}", envelope.eventType());
            return;
        }
        consume(envelope, SCHEMA_REFERENCE);
    }

    @Override
    protected void handle(EventEnvelope<BetRegisteredData> envelope) {
        Instant occurredAt = envelope.timestamp();
        placeBetApplicationService.handlePoolRegisterAccepted(envelope.payload(), occurredAt);
    }
}
