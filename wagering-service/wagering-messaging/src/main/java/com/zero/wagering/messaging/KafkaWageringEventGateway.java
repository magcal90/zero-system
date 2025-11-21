package com.zero.wagering.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetPlacementRequestedData;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import com.zero.common.domain.events.ticket.TicketIssuedData;
import com.zero.common.domain.events.ticket.TicketUpdatedData;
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
    public void publishBetRequested(EventEnvelope<BetPlacementRequestedData> envelope) {
        publisher.publish(KafkaTopics.WAGERING_EVENTS, envelope);
    }

    @Override
    public void publishBetPlaced(EventEnvelope<BetPlacedData> envelope) {
        publisher.publish(KafkaTopics.WAGERING_EVENTS, envelope);
    }

    @Override
    public void publishPoolRegistrationRequested(EventEnvelope<PoolRegistrationRequestedData> envelope) {
        publisher.publish(KafkaTopics.POOL_COMMANDS, envelope);
    }

    @Override
    public void publishWalletDebitRequested(EventEnvelope<WalletDebitRequestedData> envelope) {
        publisher.publish(KafkaTopics.WALLET_COMMANDS, envelope);
    }

    @Override
    public void publishWalletRefundRequested(EventEnvelope<WalletRefundRequestedData> envelope) {
        publisher.publish(KafkaTopics.WALLET_COMMANDS, envelope);
    }

    @Override
    public void publishTicketIssued(EventEnvelope<TicketIssuedData> envelope) {
        publisher.publish(KafkaTopics.TICKET_EVENTS, envelope);
    }

    @Override
    public void publishTicketUpdated(EventEnvelope<TicketUpdatedData> envelope) {
        publisher.publish(KafkaTopics.TICKET_EVENTS, envelope);
    }
}
