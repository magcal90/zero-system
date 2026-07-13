package com.zero.settlement.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetSettledData;
import com.zero.common.domain.events.bets.BetSettlementStatus;
import com.zero.common.domain.events.dividend.CarryForwardDividendDeclaredData;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.common.domain.events.settlement.BetAdjustmentComputedData;
import com.zero.common.domain.events.settlement.BetAdjustmentReason;
import com.zero.common.domain.events.settlement.SettlementCompletedData;
import com.zero.infrastructure.outbox.OutboxEventWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class OutboxPublishingSettlementEventGatewayTest {

    private OutboxEventWriter outboxWriter;
    private OutboxPublishingSettlementEventGateway gateway;

    @BeforeEach
    void setup() {
        outboxWriter = mock(OutboxEventWriter.class);
        gateway = new OutboxPublishingSettlementEventGateway(outboxWriter);
    }

    @Test
    void persistsBetSettledOutboxEvent() {
        BetSettledData payload = new BetSettledData(
                "bet-11", "ticket-11", "acct-11", "pool-11", "settlement-11",
                BetSettlementStatus.WON, new BigDecimal("10.00"), BigDecimal.ZERO,
                "HKD", Instant.parse("2025-01-06T09:30:00Z"));
        EventEnvelope<BetSettledData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(), "betting.bet.settled.v1", "v1",
                payload.settledAt(), payload.betId(), "settlement-service", payload);

        gateway.publishBetSettled(envelope);

        verifyPersist("bet-11", KafkaTopics.SETTLEMENT_EVENTS, "betting.bet.settled.v1");
    }

    @Test
    void persistsSettlementCompletedOutboxEvent() {
        SettlementCompletedData payload = new SettlementCompletedData(
                "settlement-22", "pool-22", new BigDecimal("100.00"), 5L,
                "COMPLETED", Instant.parse("2025-01-06T10:00:00Z"), "HKD");
        EventEnvelope<SettlementCompletedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(), "betting.settlement.completed.v1", "v1",
                payload.completedAt(), payload.poolId(), "settlement-service", payload);

        gateway.publishSettlementCompleted(envelope);

        verifyPersist("settlement-22", KafkaTopics.SETTLEMENT_EVENTS, "betting.settlement.completed.v1");
    }

    @Test
    void persistsBetAdjustmentComputedOutboxEvent() {
        BetAdjustmentComputedData payload = new BetAdjustmentComputedData(
                "bet-44", "ticket-44", "acct-44", "race-44", "pool-44", 1, 2,
                new BigDecimal("20.00"), new BigDecimal("15.00"), new BigDecimal("-5.00"),
                BetAdjustmentReason.RESULT_RECTIFIED, Instant.parse("2025-01-06T10:30:00Z"),
                "HKD", "WALLET_ACCOUNT", "RECTIFIABLE");
        EventEnvelope<BetAdjustmentComputedData> envelope = new EventEnvelope<>(
                "adj-44", "bet-adjustment.computed.v1", "v1",
                payload.occurredAt(), payload.poolId(), "settlement-service", payload);

        gateway.publishBetAdjustmentComputed(envelope);

        verifyPersist("bet-44", KafkaTopics.SETTLEMENT_EVENTS, "bet-adjustment.computed.v1");
    }

    @Test
    void persistsDividendDeclaredOutboxEvent() {
        DividendDeclaredData payload = new DividendDeclaredData(
                "pool-9",
                "race-9",
                Instant.parse("2025-01-06T11:00:00Z"),
                java.util.Map.of(1, BigDecimal.TEN),
                "DIVIDEND_RULE_V1",
                "HALF_UP",
                "HKD",
                BigDecimal.ZERO,
                false,
                1,
                1,
                0);
        EventEnvelope<DividendDeclaredData> envelope = new EventEnvelope<>(
                "div-1", "betting.dividend.declared.v1", "v1",
                payload.declaredAt(), payload.poolId(), "settlement-service", payload);

        gateway.publishDividendDeclared(envelope);

        verifyPersist("pool-9", KafkaTopics.DIVIDEND_EVENTS, "betting.dividend.declared.v1");
    }

    @Test
    void persistsCarryForwardDividendDeclaredOutboxEvent() {
        CarryForwardDividendDeclaredData payload = new CarryForwardDividendDeclaredData(
                "div-9",
                "race-9",
                "TIERCE",
                new BigDecimal("1050.00"),
                Instant.parse("2025-01-06T11:00:00Z")
        );
        EventEnvelope<CarryForwardDividendDeclaredData> envelope = new EventEnvelope<>(
                "cf-1", "settlement.carry-forward.dividend-declared.v1", "v1",
                payload.declaredAt(), payload.sourceDividendDeclarationId(), "settlement-service", payload);

        gateway.publishCarryForwardDividendDeclared(envelope);

        verifyPersist("div-9", KafkaTopics.DIVIDEND_EVENTS, "settlement.carry-forward.dividend-declared.v1");
    }

    private void verifyPersist(String aggregateId, String topic, String eventType) {
        ArgumentCaptor<EventEnvelope> envelopeCaptor = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxWriter).persist(eq("SETTLEMENT"), eq(aggregateId), eq(topic), envelopeCaptor.capture());
        assertThat(envelopeCaptor.getValue().eventType()).isEqualTo(eventType);
    }
}
