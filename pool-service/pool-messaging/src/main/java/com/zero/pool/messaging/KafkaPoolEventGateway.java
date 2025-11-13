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
import com.zero.pool.domain.application.service.PoolEventGateway;
import org.springframework.stereotype.Component;

/**
 * Publishes pool updates to Kafka.
 */
@Component("kafkaPoolEventGateway")
public class KafkaPoolEventGateway implements PoolEventGateway {

    private final KafkaEventPublisher publisher;

    public KafkaPoolEventGateway(KafkaEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void publishPoolUpdated(EventEnvelope<PoolUpdatedData> envelope) {
        publisher.publish(KafkaTopics.POOL_EVENTS, envelope);
    }

    @Override
    public void publishPoolSnapshot(EventEnvelope<PoolSnapshotData> envelope) {
        publisher.publish(KafkaTopics.POOL_EVENTS, envelope);
    }

    @Override
    public void publishBetRegistered(EventEnvelope<BetRegisteredData> envelope) {
        publisher.publish(KafkaTopics.POOL_EVENTS, envelope);
    }

    @Override
    public void publishBetRejected(EventEnvelope<BetRejectedData> envelope) {
        publisher.publish(KafkaTopics.POOL_EVENTS, envelope);
    }

    @Override
    public void publishPoolRegisterAccepted(EventEnvelope<PoolRegisterAcceptedData> envelope) {
        publisher.publish(KafkaTopics.POOL_EVENTS, envelope);
    }

    @Override
    public void publishPoolRegisterRejected(EventEnvelope<PoolRegisterRejectedData> envelope) {
        publisher.publish(KafkaTopics.POOL_EVENTS, envelope);
    }

    @Override
    public void publishPoolTotalsUpdated(EventEnvelope<PoolTotalsUpdatedData> envelope) {
        publisher.publish(KafkaTopics.POOL_EVENTS, envelope);
    }
}
