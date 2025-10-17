package com.zero.wallet.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletCreditedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletDebitFailedData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KafkaWalletEventGatewayTest {

    private RecordingPublisher publisher;
    private KafkaWalletEventGateway gateway;

    @BeforeEach
    void setUp() {
        publisher = new RecordingPublisher();
        gateway = new KafkaWalletEventGateway(publisher);
    }

    @Test
    void publishesWalletDebitedEventsToWalletTopic() {
        WalletDebitedData payload = new WalletDebitedData(
                "wallet-1",
                "account-1",
                "txn-1",
                BigDecimal.ONE,
                BigDecimal.ZERO,
                "HKD",
                "bet-1",
                Instant.now()
        );

        EventEnvelope<WalletDebitedData> envelope = envelope(payload);

        gateway.publishWalletDebited(envelope);

        assertEquals(KafkaTopics.WALLET_EVENTS, publisher.topic);
        assertEquals(envelope, publisher.envelope);
    }

    @Test
    void publishesWalletCreditedEventsToWalletTopic() {
        WalletCreditedData payload = new WalletCreditedData(
                "wallet-2",
                "account-2",
                "txn-2",
                BigDecimal.TEN,
                BigDecimal.TEN,
                "HKD",
                "payout-1",
                "PAYOUT",
                Instant.now()
        );

        EventEnvelope<WalletCreditedData> envelope = envelope(payload);

        gateway.publishWalletCredited(envelope);

        assertEquals(KafkaTopics.WALLET_EVENTS, publisher.topic);
        assertEquals(envelope, publisher.envelope);
    }

    @Test
    void publishesWalletRefundedEventsToWalletTopic() {
        WalletRefundedData payload = new WalletRefundedData(
                "wallet-3",
                "account-3",
                "txn-3",
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(15),
                "HKD",
                "refund-1",
                "Scratched horse",
                Instant.now()
        );

        EventEnvelope<WalletRefundedData> envelope = envelope(payload);

        gateway.publishWalletRefunded(envelope);

        assertEquals(KafkaTopics.WALLET_EVENTS, publisher.topic);
        assertEquals(envelope, publisher.envelope);
    }

    @Test
    void publishesWalletDebitFailedEventsToWalletTopic() {
        WalletDebitFailedData payload = new WalletDebitFailedData(
                "wallet-4",
                BigDecimal.valueOf(30),
                "bet-4",
                "INSUFFICIENT_FUNDS"
        );

        EventEnvelope<WalletDebitFailedData> envelope = envelope(payload);

        gateway.publishWalletDebitFailed(envelope);

        assertEquals(KafkaTopics.WALLET_EVENTS, publisher.topic);
        assertEquals(envelope, publisher.envelope);
    }

    private <T> EventEnvelope<T> envelope(T payload) {
        return new EventEnvelope<>(
                "event-" + payload.hashCode(),
                "wallet.event.v1",
                "v1",
                Instant.now(),
                "corr-" + payload.hashCode(),
                "wallet-service",
                payload
        );
    }

    private static final class RecordingPublisher extends KafkaEventPublisher {

        private String topic;
        private EventEnvelope<?> envelope;

        private RecordingPublisher() {
            super(null, null);
        }

        @Override
        public <T> void publish(String topic, EventEnvelope<T> envelope) {
            this.topic = topic;
            this.envelope = envelope;
        }
    }
}
