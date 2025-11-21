package com.zero.wallet.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletCreditedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletDebitFailedData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.infrastructure.outbox.OutboxMessageWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class OutboxPublishingWalletEventGatewayTest {

    private OutboxMessageWriter outboxWriter;
    private OutboxPublishingWalletEventGateway gateway;

    @BeforeEach
    void setUp() {
        outboxWriter = mock(OutboxMessageWriter.class);
        gateway = new OutboxPublishingWalletEventGateway(outboxWriter);
    }

    @Test
    void persistsDebitedEvent() {
        WalletDebitedData payload = new WalletDebitedData(
                "wallet-1",
                "acct-1",
                "txn-1",
                BigDecimal.TEN,
                BigDecimal.valueOf(90),
                "HKD",
                "bet-1",
                Instant.parse("2025-01-01T00:00:00Z")
        );
        EventEnvelope<WalletDebitedData> envelope = new EventEnvelope<>(
                "evt-1",
                "account.wallet.debited.v1",
                "v1",
                Instant.parse("2025-01-01T00:00:00Z"),
                "corr-1",
                "wallet-service",
                payload
        );

        gateway.publishWalletDebited(envelope);

        verify(outboxWriter).persist(KafkaTopics.WALLET_EVENTS, "wallet-1", envelope);
    }

    @Test
    void persistsCreditedEvent() {
        WalletCreditedData payload = new WalletCreditedData(
                "wallet-2",
                "acct-2",
                "txn-2",
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(105),
                "HKD",
                "settlement-1",
                "PAYOUT",
                Instant.parse("2025-01-02T00:00:00Z")
        );
        EventEnvelope<WalletCreditedData> envelope = new EventEnvelope<>(
                "evt-2",
                "account.wallet.credited.v1",
                "v1",
                Instant.parse("2025-01-02T00:00:00Z"),
                "corr-2",
                "wallet-service",
                payload
        );

        gateway.publishWalletCredited(envelope);

        verify(outboxWriter).persist(KafkaTopics.WALLET_EVENTS, "wallet-2", envelope);
    }

    @Test
    void persistsRefundedEvent() {
        WalletRefundedData payload = new WalletRefundedData(
                "wallet-3",
                "acct-3",
                "txn-3",
                BigDecimal.valueOf(12),
                BigDecimal.valueOf(112),
                "HKD",
                "bet-2",
                "REJECTED",
                Instant.parse("2025-01-03T00:00:00Z")
        );
        EventEnvelope<WalletRefundedData> envelope = new EventEnvelope<>(
                "evt-3",
                "account.wallet.refunded.v1",
                "v1",
                Instant.parse("2025-01-03T00:00:00Z"),
                "corr-3",
                "wallet-service",
                payload
        );

        gateway.publishWalletRefunded(envelope);

        verify(outboxWriter).persist(KafkaTopics.WALLET_EVENTS, "wallet-3", envelope);
    }

    @Test
    void persistsDebitFailedEvent() {
        WalletDebitFailedData payload = new WalletDebitFailedData(
                "wallet-4",
                BigDecimal.valueOf(50),
                "bet-3",
                "INSUFFICIENT_FUNDS"
        );
        EventEnvelope<WalletDebitFailedData> envelope = new EventEnvelope<>(
                "evt-4",
                "account.wallet.debit-failed.v1",
                "v1",
                Instant.parse("2025-01-04T00:00:00Z"),
                "corr-4",
                "wallet-service",
                payload
        );

        gateway.publishWalletDebitFailed(envelope);

        verify(outboxWriter).persist(KafkaTopics.WALLET_EVENTS, "wallet-4", envelope);
    }
}
