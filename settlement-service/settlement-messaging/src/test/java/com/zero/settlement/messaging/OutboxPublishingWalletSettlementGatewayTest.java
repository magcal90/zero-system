package com.zero.settlement.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetSettledData;
import com.zero.common.domain.events.bets.BetSettlementStatus;
import com.zero.common.domain.events.wallet.WalletCreditRequestedData;
import com.zero.infrastructure.outbox.OutboxEventWriter;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class OutboxPublishingWalletSettlementGatewayTest {

    private OutboxEventWriter outboxWriter;
    private OutboxPublishingWalletSettlementGateway gateway;

    @BeforeEach
    void setup() {
        outboxWriter = mock(OutboxEventWriter.class);
        gateway = new OutboxPublishingWalletSettlementGateway(outboxWriter);
    }

    @Test
    void requestPayoutPersistsOutboxEvent() {
        BetSettledData payload = new BetSettledData(
                "bet-1", "ticket-1", "account-123", "pool-5", "settlement-7",
                BetSettlementStatus.WON, new BigDecimal("88.40"), BigDecimal.ZERO,
                "HKD", Instant.parse("2025-01-05T10:15:30Z"));
        EventEnvelope<BetSettledData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(), "betting.bet.settled.v1", "v1",
                payload.settledAt(), payload.betId(), "settlement-service", payload);

        gateway.requestPayout(envelope);

        ArgumentCaptor<EventEnvelope> captor = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxWriter).persist(eq("WALLET"), eq("account-123"), eq(KafkaTopics.WALLET_COMMANDS), captor.capture());
        EventEnvelope<?> published = captor.getValue();
        assertThat(published.eventType()).isEqualTo("account.wallet.credit.requested.v1");
        WalletCreditRequestedData walletPayload = (WalletCreditRequestedData) published.payload();
        assertThat(walletPayload.reason()).isEqualTo("SETTLEMENT_PAYOUT");
    }

    @Test
    void requestRefundSkipsWhenAccountMissing() {
        BetSettledData payload = new BetSettledData(
                "bet-2", "ticket-2", null, "pool-8", "settlement-9",
                BetSettlementStatus.REFUNDED, BigDecimal.ZERO, new BigDecimal("5.00"),
                "HKD", Instant.parse("2025-01-05T10:25:30Z"));
        EventEnvelope<BetSettledData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(), "betting.bet.settled.v1", "v1",
                payload.settledAt(), payload.betId(), "settlement-service", payload);

        gateway.requestRefund(envelope);

        verify(outboxWriter, never()).persist(any(), any(), any(), any());
    }

    @Test
    void requestRefundPersistsWalletCreditRequestedWithRefundReason() {
        BetSettledData payload = new BetSettledData(
                "bet-3", "ticket-3", "account-456", "pool-9", "settlement-11",
                BetSettlementStatus.REFUNDED, BigDecimal.ZERO, new BigDecimal("5.00"),
                "HKD", Instant.parse("2025-01-05T10:25:30Z"));
        EventEnvelope<BetSettledData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(), "betting.bet.settled.v1", "v1",
                payload.settledAt(), payload.betId(), "settlement-service", payload);

        gateway.requestRefund(envelope);

        ArgumentCaptor<EventEnvelope> captor = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxWriter).persist(eq("WALLET"), eq("account-456"), eq(KafkaTopics.WALLET_COMMANDS), captor.capture());
        WalletCreditRequestedData walletPayload = (WalletCreditRequestedData) captor.getValue().payload();
        assertThat(walletPayload.reason()).isEqualTo("SETTLEMENT_REFUND");
    }
}
