package com.zero.wagering.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetPlacementRequestedData;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;
import com.zero.common.domain.events.ticket.TicketIssuedData;
import com.zero.common.domain.events.ticket.TicketUpdatedData;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import com.zero.infrastructure.outbox.OutboxMessageWriter;
import com.zero.wagering.domain.application.service.WageringEventGateway;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Persists wagering-domain events to the shared transactional outbox.
 */
@Component
@Primary
public class OutboxPublishingWageringEventGateway implements WageringEventGateway {

    private final OutboxMessageWriter outboxWriter;
    private final KafkaEventPublisher kafkaEventPublisher;

    public OutboxPublishingWageringEventGateway(OutboxMessageWriter outboxWriter,
                                                KafkaEventPublisher kafkaEventPublisher) {
        this.outboxWriter = outboxWriter;
        this.kafkaEventPublisher = kafkaEventPublisher;
    }

    @Override
    public void publishBetRequested(EventEnvelope<BetPlacementRequestedData> envelope) {
        outboxWriter.persist(KafkaTopics.WAGERING_EVENTS, envelope.payload().betId(), envelope);
        kafkaEventPublisher.publish(KafkaTopics.WAGERING_EVENTS, envelope);
    }

    @Override
    public void publishBetPlaced(EventEnvelope<BetPlacedData> envelope) {
        outboxWriter.persist(KafkaTopics.WAGERING_EVENTS, envelope.payload().betId(), envelope);
        kafkaEventPublisher.publish(KafkaTopics.WAGERING_EVENTS, envelope);
    }

    @Override
    public void publishPoolRegistrationRequested(EventEnvelope<PoolRegistrationRequestedData> envelope) {
        outboxWriter.persist(KafkaTopics.POOL_COMMANDS, envelope.payload().betId(), envelope);
        kafkaEventPublisher.publish(KafkaTopics.POOL_COMMANDS, envelope);
    }

    @Override
    public void publishWalletDebitRequested(EventEnvelope<WalletDebitRequestedData> envelope) {
        outboxWriter.persist(KafkaTopics.WALLET_COMMANDS, envelope.payload().walletId(), envelope);
        kafkaEventPublisher.publish(KafkaTopics.WALLET_COMMANDS, envelope);
    }

    @Override
    public void publishWalletRefundRequested(EventEnvelope<WalletRefundRequestedData> envelope) {
        outboxWriter.persist(KafkaTopics.WALLET_COMMANDS, envelope.payload().walletId(), envelope);
        kafkaEventPublisher.publish(KafkaTopics.WALLET_COMMANDS, envelope);
    }

    @Override
    public void publishTicketIssued(EventEnvelope<TicketIssuedData> envelope) {
        outboxWriter.persist(KafkaTopics.TICKET_EVENTS, envelope.payload().ticketId(), envelope);
        kafkaEventPublisher.publish(KafkaTopics.TICKET_EVENTS, envelope);
    }

    @Override
    public void publishTicketUpdated(EventEnvelope<TicketUpdatedData> envelope) {
        outboxWriter.persist(KafkaTopics.TICKET_EVENTS, envelope.payload().ticketId(), envelope);
        kafkaEventPublisher.publish(KafkaTopics.TICKET_EVENTS, envelope);
    }
}
