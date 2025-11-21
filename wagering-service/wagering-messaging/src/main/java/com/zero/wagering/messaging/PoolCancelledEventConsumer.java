package com.zero.wagering.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.pool.PoolCancelledData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Captures pool cancellations/voids to stop accepting bets.
 */
@Component
class PoolCancelledEventConsumer extends KafkaEventConsumer<PoolCancelledData> {

    private static final Logger log = LoggerFactory.getLogger(PoolCancelledEventConsumer.class);
    private static final String EVENT_TYPE = "pool.cancelled.v1";
    private static final String SCHEMA_REFERENCE = "events/pool.cancelled.v1.json";

    private final PoolStateProjection projection;

    PoolCancelledEventConsumer(PoolStateProjection projection,
                               EnvelopeValidator envelopeValidator,
                               PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.projection = projection;
    }

    @KafkaListener(topics = KafkaTopics.POOL_EVENTS, groupId = "wagering-pool-cancelled")
    public void onMessage(@Payload EventEnvelope<PoolCancelledData> envelope) {
        if (!EVENT_TYPE.equals(envelope.eventType())) {
            log.debug("Ignoring pool event {}", envelope.eventType());
            return;
        }
        consume(envelope, SCHEMA_REFERENCE);
    }

    @Override
    protected void handle(EventEnvelope<PoolCancelledData> envelope) {
        PoolCancelledData data = envelope.payload();
        projection.markClosed(data.poolId(), data.raceId(), data.cancelledAt());
    }
}
