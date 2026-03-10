package com.zero.wagering.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.race.RaceClosedData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Listens for race closures and locks all pools tied to the race.
 */
@Component
class RaceClosedEventConsumer extends KafkaEventConsumer<RaceClosedData> {

    private static final Logger log = LoggerFactory.getLogger(RaceClosedEventConsumer.class);
    private static final String EVENT_TYPE = "race.closed.v1";

    private final PoolStateProjection projection;
    private final ProtobufEnvelopeMapper envelopeMapper;

    RaceClosedEventConsumer(PoolStateProjection projection,
                            ProtobufEnvelopeMapper envelopeMapper,
                            EnvelopeValidator envelopeValidator,
                            PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.projection = projection;
        this.envelopeMapper = envelopeMapper;
    }

    @KafkaListener(topics = KafkaTopics.EVENT_EVENTS, groupId = "wagering-race-closed")
    public void onMessage(@Payload byte[] payload) {
        try {
            com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.parseFrom(payload);
            String eventType = proto.getMetadata().getEventType();
            if (!EVENT_TYPE.equals(eventType)) {
                log.debug("Ignoring race event {}", eventType);
                return;
            }
            EventEnvelope<RaceClosedData> envelope = envelopeMapper.fromProto(proto, RaceClosedData.class);
            consume(envelope);
        } catch (Exception ex) {
            log.error("Failed to deserialize race closed event", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<RaceClosedData> envelope) {
        RaceClosedData data = envelope.payload();
        if (data.poolIds() != null && !data.poolIds().isEmpty()) {
            projection.closePools(data.poolIds(), data.raceId(), data.closedAt());
        } else {
            projection.closePoolsForRace(data.raceId(), data.closedAt());
        }
    }
}
