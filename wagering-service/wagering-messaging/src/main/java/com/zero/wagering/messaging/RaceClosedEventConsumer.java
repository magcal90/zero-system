package com.zero.wagering.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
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
    private static final String SCHEMA_REFERENCE = "events/race.closed.v1.json";

    private final PoolStateProjection projection;

    RaceClosedEventConsumer(PoolStateProjection projection,
                            EnvelopeValidator envelopeValidator,
                            PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.projection = projection;
    }

    @KafkaListener(topics = KafkaTopics.EVENT_EVENTS, groupId = "wagering-race-closed")
    public void onMessage(@Payload EventEnvelope<RaceClosedData> envelope) {
        if (!EVENT_TYPE.equals(envelope.eventType())) {
            log.debug("Ignoring race event {}", envelope.eventType());
            return;
        }
        consume(envelope, SCHEMA_REFERENCE);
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
