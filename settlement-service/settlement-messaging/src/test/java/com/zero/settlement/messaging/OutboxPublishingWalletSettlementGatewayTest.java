package com.zero.settlement.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.protobuf.Any;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.application.messaging.ProtobufEventMapper;
import com.zero.common.dataaccess.outbox.OutboxMessageEntity;
import com.zero.common.dataaccess.outbox.OutboxMessageRepository;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetSettledData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.util.concurrent.ListenableFuture;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OutboxPublishingWalletSettlementGatewayTest {

    private OutboxMessageRepository outboxRepository;
    private KafkaTemplate<String, byte[]> kafkaTemplate;
    private ProtobufEventMapper eventMapper;
    private KafkaEventPublisher publisher;
    private OutboxPublishingWalletSettlementGateway gateway;

    @BeforeEach
    void setup() {
        outboxRepository = mock(OutboxMessageRepository.class);
        kafkaTemplate = mock(KafkaTemplate.class);
        eventMapper = mock(ProtobufEventMapper.class);
        publisher = new KafkaEventPublisher(kafkaTemplate, eventMapper);
        gateway = new OutboxPublishingWalletSettlementGateway(outboxRepository, new ObjectMapper(), publisher);

        when(eventMapper.toMessage(any())).thenReturn(Any.getDefaultInstance());
        @SuppressWarnings("unchecked")
        ListenableFuture<Object> future = (ListenableFuture<Object>) mock(ListenableFuture.class);
        when(kafkaTemplate.send(anyString(), anyString(), any())).thenReturn(future);
    }

    @Test
    void requestPayoutPersistsOutboxAndPublishes() throws Exception {
        BetSettledData payload = new BetSettledData(
                "bet-1",
                "ticket-1",
                "account-123",
                "pool-5",
                "settlement-7",
                com.zero.common.domain.events.bets.BetSettlementStatus.WON,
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

        when(outboxRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        gateway.requestPayout(envelope);

        ArgumentCaptor<OutboxMessageEntity> captor = ArgumentCaptor.forClass(OutboxMessageEntity.class);
        verify(outboxRepository).save(captor.capture());
        OutboxMessageEntity saved = captor.getValue();
        assertThat(saved.getAggregateType()).isEqualTo("WALLET");
        assertThat(saved.getAggregateId()).isEqualTo("account-123");
        assertThat(saved.getEventType()).isEqualTo("account.wallet.credit.requested.v1");

        Map<?, ?> storedEnvelope = new ObjectMapper().readValue(saved.getPayload(), Map.class);
        @SuppressWarnings("unchecked")
        Map<String, Object> storedPayload = (Map<String, Object>) storedEnvelope.get("payload");
        assertThat(storedPayload.get("requestId")).isNotNull();

        verify(kafkaTemplate).send(org.mockito.ArgumentMatchers.eq(KafkaTopics.WALLET_EVENTS), anyString(), any());
    }

    @Test
    void requestRefundSkipsWhenAccountMissing() {
        BetSettledData payload = new BetSettledData(
                "bet-2",
                "ticket-2",
                null,
                "pool-8",
                "settlement-9",
                com.zero.common.domain.events.bets.BetSettlementStatus.REFUNDED,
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
        verify(kafkaTemplate, never()).send(anyString(), anyString(), any());
    }
}
