package com.zero.wallet.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletCreditedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletDebitFailedData;
import com.zero.common.domain.events.wallet.ReceivableCreatedData;
import com.zero.common.domain.events.wallet.ReceivableReducedData;
import com.zero.common.domain.events.wallet.ReceivableSettledData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.infrastructure.outbox.OutboxEventWriter;
import com.zero.wallet.domain.application.service.WalletEventGateway;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persists wallet domain events to the Debezium CDC outbox table.
 */
@Component
@Primary
public class OutboxPublishingWalletEventGateway implements WalletEventGateway {

    private static final String AGGREGATE_TYPE = "wallet";
    private static final String EVENT_TOPIC = KafkaTopics.WALLET_EVENTS;

    private final OutboxEventWriter outboxWriter;

    public OutboxPublishingWalletEventGateway(OutboxEventWriter outboxWriter) {
        this.outboxWriter = outboxWriter;
    }

    @Override
    @Transactional
    public void publishWalletDebited(EventEnvelope<WalletDebitedData> envelope) {
        persist(envelope, envelope.payload().walletId());
    }

    @Override
    @Transactional
    public void publishWalletCredited(EventEnvelope<WalletCreditedData> envelope) {
        persist(envelope, envelope.payload().walletId());
    }

    @Override
    @Transactional
    public void publishWalletRefunded(EventEnvelope<WalletRefundedData> envelope) {
        persist(envelope, envelope.payload().walletId());
    }

    @Override
    @Transactional
    public void publishWalletDebitFailed(EventEnvelope<WalletDebitFailedData> envelope) {
        persist(envelope, envelope.payload().walletId());
    }

    @Override
    @Transactional
    public void publishReceivableCreated(EventEnvelope<ReceivableCreatedData> envelope) {
        persist(envelope, envelope.payload().walletId());
    }

    @Override
    @Transactional
    public void publishReceivableReduced(EventEnvelope<ReceivableReducedData> envelope) {
        persist(envelope, envelope.payload().walletId());
    }

    @Override
    @Transactional
    public void publishReceivableSettled(EventEnvelope<ReceivableSettledData> envelope) {
        persist(envelope, envelope.payload().walletId());
    }

    private void persist(EventEnvelope<?> envelope, String aggregateId) {
        outboxWriter.persist(AGGREGATE_TYPE, aggregateId, EVENT_TOPIC, envelope);
    }
}
