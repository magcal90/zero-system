package com.zero.pool.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.pool.PoolRegisterAcceptedData;
import com.zero.common.domain.events.pool.PoolRegisterRejectedData;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.pool.PoolTotalsUpdatedData;
import com.zero.common.domain.events.pool.PoolUpdatedData;
import com.zero.infrastructure.outbox.OutboxEventWriter;
import com.zero.pool.domain.application.service.PoolEventGateway;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persists pool-domain events to the shared outbox for asynchronous publishing.
 */
@Component
@Primary
public class OutboxPublishingPoolEventGateway implements PoolEventGateway {

    private static final String AGGREGATE_TYPE_POOL = "pool";
    private static final String AGGREGATE_TYPE_BET = "bet";

    private final OutboxEventWriter outboxWriter;

    public OutboxPublishingPoolEventGateway(OutboxEventWriter outboxWriter) {
        this.outboxWriter = outboxWriter;
    }

    @Override
    @Transactional
    public void publishPoolUpdated(EventEnvelope<PoolUpdatedData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_POOL, envelope.payload().poolId(), KafkaTopics.POOL_EVENTS, envelope);
    }

    @Override
    @Transactional
    public void publishPoolSnapshot(EventEnvelope<PoolSnapshotData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_POOL, envelope.payload().poolId(), KafkaTopics.POOL_EVENTS, envelope);
    }

    @Override
    @Transactional
    public void publishBetRegistered(EventEnvelope<BetRegisteredData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_BET, envelope.payload().betId(), KafkaTopics.POOL_EVENTS, envelope);
    }

    @Override
    @Transactional
    public void publishBetRejected(EventEnvelope<BetRejectedData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_BET, envelope.payload().betId(), KafkaTopics.POOL_EVENTS, envelope);
    }

    @Override
    @Transactional
    public void publishPoolRegisterAccepted(EventEnvelope<PoolRegisterAcceptedData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_POOL, envelope.payload().poolId(), KafkaTopics.POOL_EVENTS, envelope);
    }

    @Override
    @Transactional
    public void publishPoolRegisterRejected(EventEnvelope<PoolRegisterRejectedData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_POOL, envelope.payload().poolId(), KafkaTopics.POOL_EVENTS, envelope);
    }

    @Override
    @Transactional
    public void publishPoolTotalsUpdated(EventEnvelope<PoolTotalsUpdatedData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_POOL, envelope.payload().poolId(), KafkaTopics.POOL_EVENTS, envelope);
    }
}
