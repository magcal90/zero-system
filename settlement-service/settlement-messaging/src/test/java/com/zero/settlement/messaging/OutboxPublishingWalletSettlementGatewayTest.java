package com.zero.settlement.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.protobuf.Any;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
import com.zero.common.application.messaging.ProtobufEventMapper;
import com.zero.common.dataaccess.outbox.OutboxMessageEntity;
import com.zero.common.dataaccess.outbox.OutboxMessageRepository;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetSettledData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.util.concurrent.SettableListenableFuture;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OutboxPublishingWalletSettlementGatewayTest {

    private OutboxMessageRepository outboxRepository;
    private KafkaTemplate<String, byte[]> kafkaTemplate;
    private ProtobufEventMapper eventMapper;
    private ProtobufEnvelopeMapper envelopeMapper;
    private KafkaEventPublisher publisher;
    private OutboxPublishingWalletSettlementGateway gateway;

    @BeforeEach
    void setup() {
        outboxRepository = mock(OutboxMessageRepository.class);
        kafkaTemplate = mock(KafkaTemplate.class);
        eventMapper = mock(ProtobufEventMapper.class);
        envelopeMapper = new ProtobufEnvelopeMapper(eventMapper);
        publisher = new KafkaEventPublisher(kafkaTemplate, envelopeMapper);
        gateway = new OutboxPublishingWalletSettlementGateway(outboxRepository, new ObjectMapper(), publisher);

        when(eventMapper.toMessage(any())).thenReturn(Any.getDefaultInstance());
        SettableListenableFuture<SendResult<String, byte[]>> future = new SettableListenableFuture<>();
        future.set(new SendResult<>(
                new ProducerRecord<>(KafkaTopics.WALLET_COMMANDS, "key", new byte[0]),
                null
        ));
        when(kafkaTemplate.send(any(ProducerRecord.class))).thenReturn(future);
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

        ArgumentCaptor<ProducerRecord<String, byte[]>> recordCaptor = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate).send(recordCaptor.capture());
        ProducerRecord<String, byte[]> record = recordCaptor.getValue();
        assertThat(record.topic()).isEqualTo(KafkaTopics.WALLET_COMMANDS);
        assertThat(record.key()).isEqualTo(payload.accountId());
        assertThat(new String(record.headers().lastHeader("message-id").value())).isEqualTo(envelope.eventId());
        assertThat(new String(record.headers().lastHeader("reason").value())).isEqualTo("SETTLEMENT_PAYOUT");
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
        verify(kafkaTemplate, never()).send(any(ProducerRecord.class));
}
}
