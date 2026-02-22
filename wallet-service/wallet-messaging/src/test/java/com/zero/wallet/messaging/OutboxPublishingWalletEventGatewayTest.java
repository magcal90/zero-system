package com.zero.wallet.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletCreditedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletDebitFailedData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.wallet.dataaccess.OutboxEventEntity;
import com.zero.wallet.dataaccess.OutboxEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OutboxPublishingWalletEventGatewayTest {

    private OutboxEventRepository repository;
    private OutboxPublishingWalletEventGateway gateway;

    @BeforeEach
    void setUp() {
        repository = mock(OutboxEventRepository.class);
        com.fasterxml.jackson.databind.ObjectMapper objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();
        objectMapper.findAndRegisterModules();
        gateway = new OutboxPublishingWalletEventGateway(repository, objectMapper);
        when(repository.save(org.mockito.ArgumentMatchers.any(OutboxEventEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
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

        org.mockito.ArgumentCaptor<OutboxEventEntity> captor = org.mockito.ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(repository).save(captor.capture());
        OutboxEventEntity saved = captor.getValue();
        assertThat(saved.getTopic()).isEqualTo(KafkaTopics.WALLET_EVENTS);
        assertThat(saved.getAggregateId()).isEqualTo("wallet-1");
        assertThat(saved.getEventType()).isEqualTo("account.wallet.debited.v1");
        assertThat(saved.getPayload()).contains("\"eventType\":\"account.wallet.debited.v1\"");
        assertThat(saved.getCreatedAt()).isNotNull();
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

        org.mockito.ArgumentCaptor<OutboxEventEntity> captor = org.mockito.ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo("account.wallet.credited.v1");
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

        org.mockito.ArgumentCaptor<OutboxEventEntity> captor = org.mockito.ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo("account.wallet.refunded.v1");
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

        org.mockito.ArgumentCaptor<OutboxEventEntity> captor = org.mockito.ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(repository).save(captor.capture());
        OutboxEventEntity saved = captor.getValue();
        assertThat(saved.getAggregateId()).isEqualTo("wallet-4");
        assertThat(saved.getEventType()).isEqualTo("account.wallet.debit-failed.v1");
        assertThat(saved.getHeaders()).contains("\"correlationId\":\"corr-4\"");
    }
}
