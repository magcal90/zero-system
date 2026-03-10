package com.zero.pool.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.pool.domain.application.service.PendingBetRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Listens for bet placements and updates pool ledgers.
 */
@Component
public class BetPlacedConsumer extends KafkaEventConsumer<BetPlacedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(BetPlacedConsumer.class);
    private static final String EVENT_TYPE_BET_PLACED = "betting.bet.placed.v1";

    private final PendingBetRepository pendingBetRepository;
    private final ProtobufEnvelopeMapper envelopeMapper;

    public BetPlacedConsumer(PendingBetRepository pendingBetRepository,
                             ProtobufEnvelopeMapper envelopeMapper,
                             EnvelopeValidator envelopeValidator,
                             PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.pendingBetRepository = pendingBetRepository;
        this.envelopeMapper = envelopeMapper;
    }

    @KafkaListener(topics = KafkaTopics.WAGERING_EVENTS, groupId = "pool-bet-placed")
    public void onMessage(@Payload byte[] payload) {
        try {
            com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.parseFrom(payload);
            String eventType = proto.getMetadata().getEventType();
            if (!EVENT_TYPE_BET_PLACED.equals(eventType)) {
                LOGGER.debug("Ignoring bet event {}", eventType);
                return;
            }
            EventEnvelope<BetPlacedData> envelope = envelopeMapper.fromProto(proto, BetPlacedData.class);
            consume(envelope);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize bet placed event", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<BetPlacedData> envelope) {
        pendingBetRepository.save(envelope.payload());
    }
}
