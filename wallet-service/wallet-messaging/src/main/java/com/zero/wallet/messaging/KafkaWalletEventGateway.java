package com.zero.wallet.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletCreditedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletDebitFailedData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.wallet.domain.application.service.WalletEventGateway;
import org.springframework.stereotype.Component;

/**
 * Kafka-backed wallet event gateway responsible for emitting wallet domain events.
 */
@Component
public class KafkaWalletEventGateway implements WalletEventGateway {

    private final KafkaEventPublisher publisher;

    public KafkaWalletEventGateway(KafkaEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void publishWalletDebited(EventEnvelope<WalletDebitedData> envelope) {
        publisher.publish(KafkaTopics.WALLET_EVENTS, envelope);
    }

    @Override
    public void publishWalletCredited(EventEnvelope<WalletCreditedData> envelope) {
        publisher.publish(KafkaTopics.WALLET_EVENTS, envelope);
    }

    @Override
    public void publishWalletRefunded(EventEnvelope<WalletRefundedData> envelope) {
        publisher.publish(KafkaTopics.WALLET_EVENTS, envelope);
    }

    @Override
    public void publishWalletDebitFailed(EventEnvelope<WalletDebitFailedData> envelope) {
        publisher.publish(KafkaTopics.WALLET_EVENTS, envelope);
    }
}
