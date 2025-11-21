package com.zero.wallet.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletCreditedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletDebitFailedData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.infrastructure.outbox.OutboxMessageWriter;
import com.zero.wallet.domain.application.service.WalletEventGateway;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persists wallet domain events to the shared outbox for asynchronous publishing.
 */
@Component
@Primary
public class OutboxPublishingWalletEventGateway implements WalletEventGateway {

    private final OutboxMessageWriter outboxWriter;

    public OutboxPublishingWalletEventGateway(OutboxMessageWriter outboxWriter) {
        this.outboxWriter = outboxWriter;
    }

    @Override
    @Transactional
    public void publishWalletDebited(EventEnvelope<WalletDebitedData> envelope) {
        outboxWriter.persist(KafkaTopics.WALLET_EVENTS, envelope.payload().walletId(), envelope);
    }

    @Override
    @Transactional
    public void publishWalletCredited(EventEnvelope<WalletCreditedData> envelope) {
        outboxWriter.persist(KafkaTopics.WALLET_EVENTS, envelope.payload().walletId(), envelope);
    }

    @Override
    @Transactional
    public void publishWalletRefunded(EventEnvelope<WalletRefundedData> envelope) {
        outboxWriter.persist(KafkaTopics.WALLET_EVENTS, envelope.payload().walletId(), envelope);
    }

    @Override
    @Transactional
    public void publishWalletDebitFailed(EventEnvelope<WalletDebitFailedData> envelope) {
        outboxWriter.persist(KafkaTopics.WALLET_EVENTS, envelope.payload().walletId(), envelope);
    }
}
