package com.zero.settlement.messaging;

import com.zero.common.application.kafka.KafkaTopics;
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

@Component
public class BetPlacedConsumer extends KafkaEventConsumer<BetPlacedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(BetPlacedConsumer.class);
    private static final String EVENT_TYPE = "betting.bet.placed.v1";
    private static final String SCHEMA_REFERENCE = "events/betting.bet.placed.v1.json";

    private final SettlementProcessingService processingService;

    public BetPlacedConsumer(SettlementProcessingService processingService,
                             EnvelopeValidator envelopeValidator,
                             PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.processingService = processingService;
    }

    @KafkaListener(topics = KafkaTopics.WAGERING_EVENTS, groupId = "settlement-bet-placed")
    public void onMessage(@Payload EventEnvelope<BetPlacedData> envelope) {
        if (!EVENT_TYPE.equals(envelope.eventType())) {
            LOGGER.debug("Ignoring bet event {}", envelope.eventType());
            return;
        }
        consume(envelope, SCHEMA_REFERENCE);
    }

    @Override
    protected void handle(EventEnvelope<BetPlacedData> envelope) {
        processingService.recordBet(envelope.payload());
    }
}
