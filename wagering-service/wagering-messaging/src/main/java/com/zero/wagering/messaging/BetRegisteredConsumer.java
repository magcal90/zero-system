package com.zero.wagering.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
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

    private final PlaceBetApplicationService placeBetApplicationService;
    private final ProtobufEnvelopeMapper envelopeMapper;

    BetRegisteredConsumer(PlaceBetApplicationService placeBetApplicationService,
                          ProtobufEnvelopeMapper envelopeMapper,
                          EnvelopeValidator envelopeValidator,
                          PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.placeBetApplicationService = placeBetApplicationService;
        this.envelopeMapper = envelopeMapper;
    }

    @KafkaListener(topics = KafkaTopics.POOL_EVENTS, groupId = "wagering-bet-registered")
    public void onMessage(@Payload byte[] payload) {
        try {
            com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.parseFrom(payload);
            String eventType = proto.getMetadata().getEventType();
            if (!EVENT_TYPE.equals(eventType)) {
                LOGGER.debug("Ignoring bet event type {}", eventType);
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
        Instant occurredAt = envelope.timestamp();
        placeBetApplicationService.handlePoolRegisterAccepted(envelope.payload(), occurredAt);
    }
}
