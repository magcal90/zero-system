package com.zero.settlement.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetSettledData;
import com.zero.common.domain.events.bets.BetSettlementStatus;
import com.zero.common.domain.events.settlement.BetAdjustmentComputedData;
import com.zero.common.domain.events.settlement.BetAdjustmentReason;
import com.zero.common.domain.events.settlement.SettlementCompletedData;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OutboxPublishingSettlementEventGatewayTest {

    private OutboxEventRepository outboxRepository;
    private KafkaEventPublisher kafkaEventPublisher;
    private OutboxPublishingSettlementEventGateway gateway;

    @BeforeEach
    void setup() {
        outboxRepository = mock(OutboxEventRepository.class);
        kafkaEventPublisher = mock(KafkaEventPublisher.class);
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();
        gateway = new OutboxPublishingSettlementEventGateway(outboxRepository, objectMapper, kafkaEventPublisher);
        when(outboxRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void persistsBetSettledOutboxEvent() {
        BetSettledData payload = new BetSettledData(
                "bet-11",
                "ticket-11",
                "acct-11",
                "pool-11",
                "settlement-11",
                BetSettlementStatus.WON,
                new BigDecimal("10.00"),
                BigDecimal.ZERO,
                "HKD",
                Instant.parse("2025-01-06T09:30:00Z")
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

        gateway.publishBetSettled(envelope);

        ArgumentCaptor<OutboxEventEntity> captor = ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(outboxRepository).save(captor.capture());
        OutboxEventEntity entity = captor.getValue();
        assertThat(entity.getAggregateType()).isEqualTo("SETTLEMENT");
        assertThat(entity.getAggregateId()).isEqualTo("bet-11");
        assertThat(entity.getEventType()).isEqualTo("betting.bet.settled.v1");
        assertThat(entity.getTopic()).isEqualTo(KafkaTopics.SETTLEMENT_EVENTS);
        assertThat(entity.getPayload()).contains("\"eventType\":\"betting.bet.settled.v1\"");
        assertThat(entity.getCreatedAt()).isNotNull();
        verify(kafkaEventPublisher).publish(eq(KafkaTopics.SETTLEMENT_EVENTS), eq(envelope));
    }

    @Test
    void persistsSettlementCompletedOutboxEvent() {
        SettlementCompletedData payload = new SettlementCompletedData(
                "settlement-22",
                "pool-22",
                new BigDecimal("100.00"),
                5L,
                "COMPLETED",
                Instant.parse("2025-01-06T10:00:00Z"),
                "HKD"
        );
        EventEnvelope<SettlementCompletedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "betting.settlement.completed.v1",
                "v1",
                payload.completedAt(),
                payload.poolId(),
                "settlement-service",
                payload
        );

        gateway.publishSettlementCompleted(envelope);

        ArgumentCaptor<OutboxEventEntity> captor = ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(outboxRepository).save(captor.capture());
        OutboxEventEntity entity = captor.getValue();
        assertThat(entity.getAggregateId()).isEqualTo("settlement-22");
        assertThat(entity.getEventType()).isEqualTo("betting.settlement.completed.v1");
        assertThat(entity.getTopic()).isEqualTo(KafkaTopics.SETTLEMENT_EVENTS);
        assertThat(entity.getPayload()).contains("\"eventType\":\"betting.settlement.completed.v1\"");
        assertThat(entity.getCreatedAt()).isNotNull();
        verify(kafkaEventPublisher).publish(eq(KafkaTopics.SETTLEMENT_EVENTS), eq(envelope));
    }

    @Test
    void persistsBetAdjustmentComputedOutboxEvent() {
        BetAdjustmentComputedData payload = new BetAdjustmentComputedData(
                "bet-44",
                "ticket-44",
                "acct-44",
                "race-44",
                "pool-44",
                1,
                2,
                new BigDecimal("20.00"),
                new BigDecimal("15.00"),
                new BigDecimal("-5.00"),
                BetAdjustmentReason.RESULT_RECTIFIED,
                Instant.parse("2025-01-06T10:30:00Z"),
                "HKD",
                "WALLET_ACCOUNT",
                "RECTIFIABLE"
        );
        EventEnvelope<BetAdjustmentComputedData> envelope = new EventEnvelope<>(
                "adj-44",
                "bet-adjustment.computed.v1",
                "v1",
                payload.occurredAt(),
                payload.poolId(),
                "settlement-service",
                payload
        );

        gateway.publishBetAdjustmentComputed(envelope);

        ArgumentCaptor<OutboxEventEntity> captor = ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(outboxRepository).save(captor.capture());
        OutboxEventEntity entity = captor.getValue();
        assertThat(entity.getAggregateId()).isEqualTo("bet-44");
        assertThat(entity.getEventType()).isEqualTo("bet-adjustment.computed.v1");
        assertThat(entity.getTopic()).isEqualTo(KafkaTopics.SETTLEMENT_EVENTS);
        assertThat(entity.getPayload()).contains("\"eventType\":\"bet-adjustment.computed.v1\"");
        verify(kafkaEventPublisher).publish(eq(KafkaTopics.SETTLEMENT_EVENTS), eq(envelope));
    }
}
