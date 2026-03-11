package com.zero.settlement.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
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

    private final SettlementProcessingService processingService;
    private final ProtobufEnvelopeMapper envelopeMapper;

    BetRegisteredConsumer(SettlementProcessingService processingService,
                          ProtobufEnvelopeMapper envelopeMapper,
                          EnvelopeValidator envelopeValidator,
                          PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.processingService = processingService;
        this.envelopeMapper = envelopeMapper;
    }

    @KafkaListener(topics = KafkaTopics.POOL_EVENTS, groupId = "settlement-bet-registered")
    public void onMessage(@Payload byte[] payload) {
        try {
            com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.parseFrom(payload);
            String eventType = proto.getMetadata().getEventType();
            if (!EVENT_TYPE.equals(eventType)) {
                LOGGER.debug("Ignoring bet registered event {}", eventType);
                return;
            }
            EventEnvelope<BetRegisteredData> envelope = envelopeMapper.fromProto(proto, BetRegisteredData.class);
            consume(envelope);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize bet registered event", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<BetRegisteredData> envelope) {
        processingService.recordRegisteredBet(envelope.payload());
    }
}
