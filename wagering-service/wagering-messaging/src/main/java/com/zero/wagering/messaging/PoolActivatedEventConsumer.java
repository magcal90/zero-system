package com.zero.wagering.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.pool.PoolActivatedData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Updates the pool projection when Event Service reports activations/openings.
 */
@Component
class PoolActivatedEventConsumer extends KafkaEventConsumer<PoolActivatedData> {

    private static final Logger log = LoggerFactory.getLogger(PoolActivatedEventConsumer.class);
    private static final String EVENT_TYPE = "pool.activated.v1";

    private final PoolStateProjection projection;
    private final ProtobufEnvelopeMapper envelopeMapper;

    PoolActivatedEventConsumer(PoolStateProjection projection,
                               ProtobufEnvelopeMapper envelopeMapper,
                               EnvelopeValidator envelopeValidator,
                               PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.projection = projection;
        this.envelopeMapper = envelopeMapper;
    }

    @KafkaListener(topics = KafkaTopics.POOL_EVENTS, groupId = "wagering-pool-activated")
    public void onMessage(@Payload byte[] payload) {
        try {
            com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.parseFrom(payload);
            String eventType = proto.getMetadata().getEventType();
            if (!EVENT_TYPE.equals(eventType)) {
                log.debug("Ignoring pool event {}", eventType);
                return;
            }
            EventEnvelope<PoolActivatedData> envelope = envelopeMapper.fromProto(proto, PoolActivatedData.class);
            consume(envelope);
        } catch (Exception ex) {
            log.error("Failed to deserialize pool activated event", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<PoolActivatedData> envelope) {
        PoolActivatedData data = envelope.payload();
        projection.markActive(data.poolId(), data.raceId(), data.activatedAt());
    }
}
