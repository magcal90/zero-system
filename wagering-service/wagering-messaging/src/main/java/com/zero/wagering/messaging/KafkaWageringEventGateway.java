package com.zero.wagering.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.wagering.domain.application.service.WageringEventGateway;
import org.springframework.stereotype.Component;

/**
 * Kafka-backed implementation of the wagering event gateway.
 */
@Component
public class KafkaWageringEventGateway implements WageringEventGateway {

    private final KafkaEventPublisher publisher;

    public KafkaWageringEventGateway(KafkaEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void publishBetPlaced(EventEnvelope<BetPlacedData> envelope) {
        publisher.publish(KafkaTopics.BET_EVENTS, envelope);
    }
}
