package com.zero.wallet.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.ReceivableCreatedData;
import com.zero.common.domain.events.wallet.ReceivableReducedData;
import com.zero.common.domain.events.wallet.ReceivableSettledData;
import com.zero.common.domain.events.wallet.WalletCreditedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletDebitFailedData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.infrastructure.outbox.OutboxEventWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class OutboxPublishingWalletEventGatewayTest {

    private OutboxEventWriter outboxWriter;
    private OutboxPublishingWalletEventGateway gateway;

    @BeforeEach
    void setUp() {
        outboxWriter = mock(OutboxEventWriter.class);
        gateway = new OutboxPublishingWalletEventGateway(outboxWriter);
    }

    @Test
    void persistsDebitedEvent() {
        WalletDebitedData payload = new WalletDebitedData(
                "wallet-1", "acct-1", "txn-1", BigDecimal.TEN, BigDecimal.valueOf(90),
                "HKD", "bet-1", Instant.parse("2025-01-01T00:00:00Z"));
        EventEnvelope<WalletDebitedData> envelope = envelope("evt-1", "account.wallet.debited.v1", payload);

        gateway.publishWalletDebited(envelope);

        verifyPersist("wallet-1", "account.wallet.debited.v1");
    }

    @Test
    void persistsCreditedEvent() {
        WalletCreditedData payload = new WalletCreditedData(
                "wallet-2", "acct-2", "txn-2", BigDecimal.valueOf(5), BigDecimal.valueOf(105),
                "HKD", "settlement-1", "PAYOUT", Instant.parse("2025-01-02T00:00:00Z"));
        EventEnvelope<WalletCreditedData> envelope = envelope("evt-2", "account.wallet.credited.v1", payload);

        gateway.publishWalletCredited(envelope);

        verifyPersist("wallet-2", "account.wallet.credited.v1");
    }

    @Test
    void persistsRefundedEvent() {
        WalletRefundedData payload = new WalletRefundedData(
                "wallet-3", "acct-3", "txn-3", BigDecimal.valueOf(12), BigDecimal.valueOf(112),
                "HKD", "bet-2", "REJECTED", Instant.parse("2025-01-03T00:00:00Z"));
        EventEnvelope<WalletRefundedData> envelope = envelope("evt-3", "account.wallet.refunded.v1", payload);

        gateway.publishWalletRefunded(envelope);

        verifyPersist("wallet-3", "account.wallet.refunded.v1");
    }

    @Test
    void persistsDebitFailedEvent() {
        WalletDebitFailedData payload = new WalletDebitFailedData(
                "wallet-4", BigDecimal.valueOf(50), "bet-3", "INSUFFICIENT_FUNDS");
        EventEnvelope<WalletDebitFailedData> envelope = envelope("evt-4", "account.wallet.debit-failed.v1", payload);

        gateway.publishWalletDebitFailed(envelope);

        verifyPersist("wallet-4", "account.wallet.debit-failed.v1");
    }

    @Test
    void persistsReceivableLifecycleEvents() {
        gateway.publishReceivableCreated(envelope("evt-r1", "receivable.created.v1",
                new ReceivableCreatedData(
                        "rec-1", "acct-1", "wallet-1", BigDecimal.valueOf(12), "HKD",
                        "bet-1", "race-1", "pool-1", 1, 2, "adj-1", "ACTIVE",
                        Instant.parse("2025-01-05T00:00:00Z"))));

        gateway.publishReceivableReduced(envelope("evt-r2", "receivable.reduced.v1",
                new ReceivableReducedData(
                        "rec-1", "wallet-1", BigDecimal.valueOf(5), BigDecimal.valueOf(7),
                        "alloc-1", "ADJUSTMENT_CREDIT", Instant.parse("2025-01-05T00:01:00Z"), "HKD")));

        gateway.publishReceivableSettled(envelope("evt-r3", "receivable.settled.v1",
                new ReceivableSettledData("rec-1", "wallet-1", Instant.parse("2025-01-05T00:02:00Z"))));

        ArgumentCaptor<EventEnvelope> captor = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxWriter, times(3)).persist(eq("wallet"), eq("wallet-1"), eq(KafkaTopics.WALLET_EVENTS), captor.capture());
        assertThat(captor.getAllValues())
                .extracting(EventEnvelope::eventType)
                .containsExactly("receivable.created.v1", "receivable.reduced.v1", "receivable.settled.v1");
    }

    private void verifyPersist(String walletId, String eventType) {
        ArgumentCaptor<EventEnvelope> envelopeCaptor = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxWriter).persist(eq("wallet"), eq(walletId), eq(KafkaTopics.WALLET_EVENTS), envelopeCaptor.capture());
        assertThat(envelopeCaptor.getValue().eventType()).isEqualTo(eventType);
    }

    private <T> EventEnvelope<T> envelope(String eventId, String eventType, T payload) {
        return new EventEnvelope<>(
                eventId,
                eventType,
                "v1",
                Instant.parse("2025-01-01T00:00:00Z"),
                "corr-" + eventId,
                "wallet-service",
                payload
        );
    }
}
