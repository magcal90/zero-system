package com.zero.settlement.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetSettledData;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.common.domain.events.settlement.SettlementCompletedData;
import com.zero.settlement.domain.application.service.SettlementEventGateway;
import org.springframework.stereotype.Component;

@Component
public class KafkaSettlementEventGateway implements SettlementEventGateway {

    private final KafkaEventPublisher publisher;

    public KafkaSettlementEventGateway(KafkaEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void publishBetSettled(EventEnvelope<BetSettledData> envelope) {
        publisher.publish(KafkaTopics.SETTLEMENT_EVENTS, envelope);
    }

    @Override
    public void publishSettlementCompleted(EventEnvelope<SettlementCompletedData> envelope) {
        publisher.publish(KafkaTopics.SETTLEMENT_EVENTS, envelope);
    }

    @Override
    public void publishDividendDeclared(EventEnvelope<DividendDeclaredData> envelope) {
        publisher.publish(KafkaTopics.DIVIDEND_EVENTS, envelope);
    }
}
