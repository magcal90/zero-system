package com.zero.wallet.messaging.bet;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRejectedData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Listens for canonical bet rejection events so wallet can respond appropriately.
 */
@Component
class BetRejectedConsumer extends KafkaEventConsumer<BetRejectedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(BetRejectedConsumer.class);
    private static final String EVENT_TYPE = "betting.bet.rejected.v1";
    private static final String SCHEMA_REFERENCE = "events/betting.bet.rejected.v1.json";

    private final WalletBetLifecycleHandler lifecycleHandler;

    BetRejectedConsumer(WalletBetLifecycleHandler lifecycleHandler,
                        EnvelopeValidator envelopeValidator,
                        PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.lifecycleHandler = lifecycleHandler;
    }

    @KafkaListener(topics = KafkaTopics.POOL_EVENTS, groupId = "wallet-bet-rejected")
    public void onMessage(@Payload EventEnvelope<BetRejectedData> envelope) {
        if (!EVENT_TYPE.equals(envelope.eventType())) {
            LOGGER.debug("Ignoring bet event type {}", envelope.eventType());
            return;
        }
        consume(envelope, SCHEMA_REFERENCE);
    }

    @Override
    protected void handle(EventEnvelope<BetRejectedData> envelope) {
        lifecycleHandler.onBetRejected(envelope.payload());
    }
}
