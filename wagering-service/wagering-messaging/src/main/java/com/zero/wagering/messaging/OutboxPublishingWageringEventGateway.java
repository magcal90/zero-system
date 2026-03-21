package com.zero.wagering.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetPlacementRequestedData;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;
import com.zero.common.domain.events.ticket.TicketIssuedData;
import com.zero.common.domain.events.ticket.TicketUpdatedData;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import com.zero.infrastructure.outbox.OutboxEventWriter;
import com.zero.wagering.domain.application.service.WageringEventGateway;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * Persists wagering-domain events to the shared transactional outbox.
 */
@Component
@Primary
public class OutboxPublishingWageringEventGateway implements WageringEventGateway {

    private static final String AGGREGATE_TYPE_WAGERING = "wagering";
    private static final String AGGREGATE_TYPE_POOL = "pool";
    private static final String AGGREGATE_TYPE_WALLET = "wallet";
    private static final String AGGREGATE_TYPE_TICKET = "ticket";

    private final OutboxEventWriter outboxWriter;

    public OutboxPublishingWageringEventGateway(OutboxEventWriter outboxWriter) {
        this.outboxWriter = outboxWriter;
    }

    @Override
    @Transactional
    public void publishBetRequested(EventEnvelope<BetPlacementRequestedData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_WAGERING, envelope.payload().betId(), KafkaTopics.WAGERING_EVENTS, envelope);
    }

    @Override
    @Transactional
    public void publishBetPlaced(EventEnvelope<BetPlacedData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_WAGERING, envelope.payload().betId(), KafkaTopics.WAGERING_EVENTS, envelope);
    }

    @Override
    @Transactional
    public void publishRollBetPlaced(EventEnvelope<Map<String, Object>> envelope) {
        Object rollBetId = envelope.payload().get("rollBetId");
        String aggregateId = rollBetId == null ? envelope.correlationId() : rollBetId.toString();
        outboxWriter.persist(AGGREGATE_TYPE_WAGERING, aggregateId, KafkaTopics.WAGERING_EVENTS, envelope);
    }

    @Override
    @Transactional
    public void publishPoolRegistrationRequested(EventEnvelope<PoolRegistrationRequestedData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_POOL, envelope.payload().betId(), KafkaTopics.POOL_COMMANDS, envelope);
    }

    @Override
    @Transactional
    public void publishWalletDebitRequested(EventEnvelope<WalletDebitRequestedData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_WALLET, envelope.payload().walletId(), KafkaTopics.WALLET_COMMANDS, envelope);
    }

    @Override
    @Transactional
    public void publishWalletRefundRequested(EventEnvelope<WalletRefundRequestedData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_WALLET, envelope.payload().walletId(), KafkaTopics.WALLET_COMMANDS, envelope);
    }

    @Override
    @Transactional
    public void publishTicketIssued(EventEnvelope<TicketIssuedData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_TICKET, envelope.payload().ticketId(), KafkaTopics.TICKET_EVENTS, envelope);
    }

    @Override
    @Transactional
    public void publishTicketUpdated(EventEnvelope<TicketUpdatedData> envelope) {
        outboxWriter.persist(AGGREGATE_TYPE_TICKET, envelope.payload().ticketId(), KafkaTopics.TICKET_EVENTS, envelope);
    }
}
