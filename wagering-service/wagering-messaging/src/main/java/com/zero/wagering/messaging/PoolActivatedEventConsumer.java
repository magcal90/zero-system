package com.zero.wagering.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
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
    private static final String SCHEMA_REFERENCE = "events/pool.activated.v1.json";

    private final PoolStateProjection projection;

    PoolActivatedEventConsumer(PoolStateProjection projection,
                               EnvelopeValidator envelopeValidator,
                               PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.projection = projection;
    }

    @KafkaListener(topics = KafkaTopics.POOL_EVENTS, groupId = "wagering-pool-activated")
    public void onMessage(@Payload EventEnvelope<PoolActivatedData> envelope) {
        if (!EVENT_TYPE.equals(envelope.eventType())) {
            log.debug("Ignoring pool event {}", envelope.eventType());
            return;
        }
        consume(envelope, SCHEMA_REFERENCE);
    }

    @Override
    protected void handle(EventEnvelope<PoolActivatedData> envelope) {
        PoolActivatedData data = envelope.payload();
        projection.markActive(data.poolId(), data.raceId(), data.activatedAt());
    }
}
