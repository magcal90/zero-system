package com.zero.settlement.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetSettledData;
import com.zero.common.domain.events.bets.BetSettlementStatus;
import com.zero.settlement.dataaccess.OutboxEventEntity;
import com.zero.settlement.dataaccess.OutboxEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OutboxPublishingWalletSettlementGatewayTest {

    private OutboxEventRepository outboxRepository;
    private OutboxPublishingWalletSettlementGateway gateway;

    @BeforeEach
    void setup() {
        outboxRepository = mock(OutboxEventRepository.class);
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();
        gateway = new OutboxPublishingWalletSettlementGateway(outboxRepository, objectMapper);
        when(outboxRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void requestPayoutPersistsOutboxEvent() {
        BetSettledData payload = new BetSettledData(
                "bet-1",
                "ticket-1",
                "account-123",
                "pool-5",
                "settlement-7",
                BetSettlementStatus.WON,
                new BigDecimal("88.40"),
                BigDecimal.ZERO,
                "HKD",
                Instant.parse("2025-01-05T10:15:30Z")
        );
        EventEnvelope<BetSettledData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "betting.bet.settled.v1",
                "v1",
                payload.settledAt(),
                payload.betId(),
                "settlement-service",
                payload
        );

        gateway.requestPayout(envelope);

        ArgumentCaptor<OutboxEventEntity> captor = ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(outboxRepository).save(captor.capture());
        OutboxEventEntity saved = captor.getValue();
        assertThat(saved.getAggregateType()).isEqualTo("WALLET");
        assertThat(saved.getAggregateId()).isEqualTo("account-123");
        assertThat(saved.getEventType()).isEqualTo("account.wallet.credit.requested.v1");
        assertThat(saved.getTopic()).isEqualTo(KafkaTopics.WALLET_COMMANDS);
        assertThat(saved.getPayload()).contains("\"eventType\":\"account.wallet.credit.requested.v1\"");
        assertThat(saved.getPayload()).contains("\"correlationId\":\"bet-1\"");
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void requestRefundSkipsWhenAccountMissing() {
        BetSettledData payload = new BetSettledData(
                "bet-2",
                "ticket-2",
                null,
                "pool-8",
                "settlement-9",
                BetSettlementStatus.REFUNDED,
                BigDecimal.ZERO,
                new BigDecimal("5.00"),
                "HKD",
                Instant.parse("2025-01-05T10:25:30Z")
        );
        EventEnvelope<BetSettledData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "betting.bet.settled.v1",
                "v1",
                payload.settledAt(),
                payload.betId(),
                "settlement-service",
                payload
        );

        gateway.requestRefund(envelope);

        verify(outboxRepository, never()).save(any());
    }

    @Test
    void requestRefundPersistsWalletCreditRequestedWithRefundReason() {
        BetSettledData payload = new BetSettledData(
                "bet-3",
                "ticket-3",
                "account-456",
                "pool-9",
                "settlement-11",
                BetSettlementStatus.REFUNDED,
                BigDecimal.ZERO,
                new BigDecimal("5.00"),
                "HKD",
                Instant.parse("2025-01-05T10:25:30Z")
        );
        EventEnvelope<BetSettledData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "betting.bet.settled.v1",
                "v1",
                payload.settledAt(),
                payload.betId(),
                "settlement-service",
                payload
        );

        gateway.requestRefund(envelope);

        ArgumentCaptor<OutboxEventEntity> captor = ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(outboxRepository).save(captor.capture());
        OutboxEventEntity saved = captor.getValue();
        assertThat(saved.getEventType()).isEqualTo("account.wallet.credit.requested.v1");
        assertThat(saved.getPayload()).contains("\"reason\":\"SETTLEMENT_REFUND\"");
    }

    @Test
    void requestPayoutPreservesUpstreamCorrelationId() {
        BetSettledData payload = new BetSettledData(
                "bet-5",
                "ticket-5",
                "account-555",
                "pool-5",
                "settlement-5",
                BetSettlementStatus.WON,
                new BigDecimal("15.00"),
                BigDecimal.ZERO,
                "HKD",
                Instant.parse("2025-01-05T10:15:30Z")
        );
        EventEnvelope<BetSettledData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "betting.bet.settled.v1",
                "v1",
                payload.settledAt(),
                "req-555",
                "settlement-service",
                payload
        );

        gateway.requestPayout(envelope);

        ArgumentCaptor<OutboxEventEntity> captor = ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(outboxRepository).save(captor.capture());
        assertThat(captor.getValue().getPayload()).contains("\"correlationId\":\"req-555\"");
    }

    @Test
    void requestIdsAreDeterministicForSameSettlementInstruction() {
        BetSettledData payload = new BetSettledData(
                "bet-4",
                "ticket-4",
                "account-789",
                "pool-1",
                "settlement-2",
                BetSettlementStatus.WON,
                new BigDecimal("12.34"),
                BigDecimal.ZERO,
                "HKD",
                Instant.parse("2025-01-05T10:25:30Z")
        );
        EventEnvelope<BetSettledData> envelope = new EventEnvelope<>(
                "bet-settled-event-1",
                "betting.bet.settled.v1",
                "v1",
                payload.settledAt(),
                payload.betId(),
                "settlement-service",
                payload
        );

        gateway.requestPayout(envelope);
        gateway.requestPayout(envelope);

        ArgumentCaptor<OutboxEventEntity> captor = ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(outboxRepository, org.mockito.Mockito.times(2)).save(captor.capture());
        String firstPayload = captor.getAllValues().get(0).getPayload();
        String secondPayload = captor.getAllValues().get(1).getPayload();
        assertThat(firstPayload).contains("\"requestId\":");
        String firstRequestId = extractRequestId(firstPayload);
        String secondRequestId = extractRequestId(secondPayload);
        assertThat(firstRequestId).isEqualTo(secondRequestId);
    }

    @Test
    void requestIdsDifferWhenAccountDiffers() {
        BetSettledData payloadA = new BetSettledData(
                "bet-6",
                "ticket-6",
                "account-a",
                "pool-6",
                "settlement-6",
                BetSettlementStatus.WON,
                new BigDecimal("20.00"),
                BigDecimal.ZERO,
                "HKD",
                Instant.parse("2025-01-05T10:25:30Z")
        );
        BetSettledData payloadB = new BetSettledData(
                "bet-6",
                "ticket-6",
                "account-b",
                "pool-6",
                "settlement-6",
                BetSettlementStatus.WON,
                new BigDecimal("20.00"),
                BigDecimal.ZERO,
                "HKD",
                Instant.parse("2025-01-05T10:25:30Z")
        );
        EventEnvelope<BetSettledData> envelopeA = new EventEnvelope<>(
                "bet-settled-event-a",
                "betting.bet.settled.v1",
                "v1",
                payloadA.settledAt(),
                payloadA.betId(),
                "settlement-service",
                payloadA
        );
        EventEnvelope<BetSettledData> envelopeB = new EventEnvelope<>(
                "bet-settled-event-b",
                "betting.bet.settled.v1",
                "v1",
                payloadB.settledAt(),
                payloadB.betId(),
                "settlement-service",
                payloadB
        );

        gateway.requestPayout(envelopeA);
        gateway.requestPayout(envelopeB);

        ArgumentCaptor<OutboxEventEntity> captor = ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(outboxRepository, org.mockito.Mockito.times(2)).save(captor.capture());
        String firstRequestId = extractRequestId(captor.getAllValues().get(0).getPayload());
        String secondRequestId = extractRequestId(captor.getAllValues().get(1).getPayload());
        assertThat(firstRequestId).isNotEqualTo(secondRequestId);
    }

    private String extractRequestId(String json) {
        int keyStart = json.indexOf("\"requestId\":\"");
        int valueStart = keyStart + "\"requestId\":\"".length();
        int valueEnd = json.indexOf('"', valueStart);
        return json.substring(valueStart, valueEnd);
    }
}
