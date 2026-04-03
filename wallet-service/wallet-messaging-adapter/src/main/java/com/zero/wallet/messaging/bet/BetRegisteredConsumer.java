package com.zero.wallet.messaging.bet;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRegisteredData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Listens for canonical bet registration events to keep wallet projections aligned with upstream state.
 */
@Component
class BetRegisteredConsumer extends KafkaEventConsumer<BetRegisteredData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(BetRegisteredConsumer.class);
    private static final String EVENT_TYPE = "betting.bet.registered.v1";

    private final WalletBetLifecycleHandler lifecycleHandler;
    private final JsonEventEnvelopeReader jsonEnvelopeReader;

    BetRegisteredConsumer(WalletBetLifecycleHandler lifecycleHandler,
                          JsonEventEnvelopeReader jsonEnvelopeReader,
                          EnvelopeValidator envelopeValidator,
                          PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.lifecycleHandler = lifecycleHandler;
        this.jsonEnvelopeReader = jsonEnvelopeReader;
    }

    @KafkaListener(topics = KafkaTopics.POOL_EVENTS, groupId = "wallet-bet-registered")
    public void onMessage(@Payload byte[] payload) {
        try {
            String eventType = jsonEnvelopeReader.eventType(payload);
            if (!EVENT_TYPE.equals(eventType)) {
                LOGGER.debug("Ignoring bet registered event type {}", eventType);
                return;
            }
            EventEnvelope<BetRegisteredData> envelope = jsonEnvelopeReader.fromJson(payload, BetRegisteredData.class);
            consume(envelope);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize bet registered event", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<BetRegisteredData> envelope) {
        lifecycleHandler.onBetRegistered(envelope.payload());
    }
}
