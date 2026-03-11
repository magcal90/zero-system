package com.zero.pool.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.pool.PoolRegisterAcceptedData;
import com.zero.common.domain.events.pool.PoolRegisterRejectedData;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.pool.PoolTotalsUpdatedData;
import com.zero.common.domain.events.pool.PoolUpdatedData;
import com.zero.infrastructure.outbox.OutboxMessageWriter;
import com.zero.pool.domain.application.service.PoolEventGateway;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Persists pool-domain events to the shared outbox for asynchronous publishing.
 */
@Component
@Primary
public class OutboxPublishingPoolEventGateway implements PoolEventGateway {

    private static final String AGGREGATE_TYPE_POOL_EVENTS = KafkaTopics.POOL_EVENTS;
    private static final String AGGREGATE_TYPE_BET_EVENTS = KafkaTopics.POOL_EVENTS;

    private final OutboxMessageWriter outboxWriter;
    private final KafkaEventPublisher kafkaEventPublisher;

    public OutboxPublishingPoolEventGateway(OutboxMessageWriter outboxWriter,
                                            KafkaEventPublisher kafkaEventPublisher) {
        this.outboxWriter = outboxWriter;
        this.kafkaEventPublisher = kafkaEventPublisher;
    }

    @Override
    public void publishPoolUpdated(EventEnvelope<PoolUpdatedData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_POOL_EVENTS, envelope.payload().poolId(), envelope);
    }

    @Override
    public void publishPoolSnapshot(EventEnvelope<PoolSnapshotData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_POOL_EVENTS, envelope.payload().poolId(), envelope);
        kafkaEventPublisher.publish(KafkaTopics.POOL_EVENTS, envelope);
    }

    @Override
    public void publishBetRegistered(EventEnvelope<BetRegisteredData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_BET_EVENTS, envelope.payload().betId(), envelope);
        kafkaEventPublisher.publish(KafkaTopics.POOL_EVENTS, envelope);
    }

    @Override
    public void publishBetRejected(EventEnvelope<BetRejectedData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_BET_EVENTS, envelope.payload().betId(), envelope);
    }

    @Override
    public void publishPoolRegisterAccepted(EventEnvelope<PoolRegisterAcceptedData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_POOL_EVENTS, envelope.payload().poolId(), envelope);
        kafkaEventPublisher.publish(KafkaTopics.POOL_EVENTS, envelope);
    }

    @Override
    public void publishPoolRegisterRejected(EventEnvelope<PoolRegisterRejectedData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_POOL_EVENTS, envelope.payload().poolId(), envelope);
        kafkaEventPublisher.publish(KafkaTopics.POOL_EVENTS, envelope);
    }

    @Override
    public void publishPoolTotalsUpdated(EventEnvelope<PoolTotalsUpdatedData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_POOL_EVENTS, envelope.payload().poolId(), envelope);
        kafkaEventPublisher.publish(KafkaTopics.POOL_EVENTS, envelope);
    }
}
