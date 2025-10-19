package com.zero.settlement.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.dataaccess.outbox.OutboxMessageEntity;
import com.zero.common.dataaccess.outbox.OutboxMessageRepository;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetSettledData;
import com.zero.common.domain.events.bets.BetSettlementStatus;
import com.zero.common.domain.events.settlement.SettlementCompletedData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OutboxPublishingSettlementEventGatewayTest {

    private OutboxMessageRepository outboxRepository;
    private KafkaSettlementEventGateway delegate;
    private OutboxPublishingSettlementEventGateway gateway;

    @BeforeEach
    void setup() {
        outboxRepository = mock(OutboxMessageRepository.class);
        delegate = mock(KafkaSettlementEventGateway.class);
        gateway = new OutboxPublishingSettlementEventGateway(outboxRepository, new ObjectMapper(), delegate);
        when(outboxRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void persistsAndDelegatesBetSettled() {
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

        ArgumentCaptor<OutboxMessageEntity> captor = ArgumentCaptor.forClass(OutboxMessageEntity.class);
        verify(outboxRepository).save(captor.capture());
        OutboxMessageEntity entity = captor.getValue();
        assertThat(entity.getAggregateType()).isEqualTo("SETTLEMENT");
        assertThat(entity.getAggregateId()).isEqualTo("bet-11");
        assertThat(entity.getEventType()).isEqualTo("betting.bet.settled.v1");
        verify(delegate).publishBetSettled(envelope);
    }

    @Test
    void persistsAndDelegatesSettlementCompleted() {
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

        ArgumentCaptor<OutboxMessageEntity> captor = ArgumentCaptor.forClass(OutboxMessageEntity.class);
        verify(outboxRepository).save(captor.capture());
        OutboxMessageEntity entity = captor.getValue();
        assertThat(entity.getAggregateId()).isEqualTo("settlement-22");
        assertThat(entity.getEventType()).isEqualTo("betting.settlement.completed.v1");
        verify(delegate).publishSettlementCompleted(envelope);
    }
}

