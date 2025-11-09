package com.zero.pool.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Kafka consumer handling pool registration commands.
 */
@Component
class PoolRegistrationConsumer extends KafkaEventConsumer<PoolRegistrationRequestedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(PoolRegistrationConsumer.class);
    private static final String EVENT_TYPE = "pool.register.requested.v1";
    private static final String SCHEMA_REFERENCE = "events/pool.register.requested.v1.json";

    private final PoolRegistrationStateStore stateStore;
    private final KafkaPoolRegistrationEventPublisher eventPublisher;

    PoolRegistrationConsumer(PoolRegistrationStateStore stateStore,
                             KafkaPoolRegistrationEventPublisher eventPublisher,
                             EnvelopeValidator envelopeValidator,
                             PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.stateStore = stateStore;
        this.eventPublisher = eventPublisher;
    }

    @KafkaListener(topics = KafkaTopics.POOL_EVENTS, groupId = "pool-register-requested")
    public void onMessage(@Payload EventEnvelope<PoolRegistrationRequestedData> envelope) {
        if (!EVENT_TYPE.equals(envelope.eventType())) {
            LOGGER.debug("Ignoring pool event type {}", envelope.eventType());
            return;
        }
        consume(envelope, SCHEMA_REFERENCE);
    }

    @Override
    protected void handle(EventEnvelope<PoolRegistrationRequestedData> envelope) {
        PoolRegistrationRequestedData payload = envelope.payload();
        Instant occurredAt = payload.requestedAt() != null ? payload.requestedAt() : Instant.now();
        PoolRegistrationRequestedContext context = new PoolRegistrationRequestedContext(payload, occurredAt);

        PoolRegistrationStateStore.PoolUpdateResult result = stateStore.register(
                payload.betId(),
                payload.poolId(),
                payload.product(),
                payload.selections(),
                payload.totalStake(),
                payload.currency(),
                occurredAt
        );

        if (result.status() == PoolRegistrationStateStore.Status.ACCEPTED) {
            eventPublisher.publishAccepted(context, result);
        } else {
            eventPublisher.publishRejected(context,
                    result.reason() != null ? result.reason() : "REJECTED",
                    result.description());
        }
    }
}
