package com.zero.common.application.messaging;

import com.google.protobuf.Message;
import com.google.type.Money;
import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.wallet.WalletCreditedData;
import com.zero.common.domain.events.wallet.WalletCreditRequestedData;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import com.zero.grpc.events.bet.v1.BetPlaced;
import com.zero.grpc.events.wallet.v1.WalletCredited;
import com.zero.grpc.events.wallet.v1.WalletCreditRequested;
import com.zero.grpc.events.wallet.v1.WalletRefundRequested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProtobufEventMapperTest {

    private final ProtobufEventMapper mapper = new ProtobufEventMapper();

    @Test
    void mapsBetPlacedPayload() {
        BetSelection selection = new BetSelection(BetPoolType.WIN, SelectionFormat.SIMPLE, List.of(0x3L));
        BetPlacedData payload = new BetPlacedData(
                "ticket-1",
                "bet-1",
                "account-1",
                "pool-1",
                selection,
                BigDecimal.valueOf(12.34),
                "HKD",
                "RETAIL_TERMINAL",
                "ACCEPTED",
                Instant.parse("2025-01-01T10:15:30Z")
        );

        EventEnvelope<BetPlacedData> envelope = new EventEnvelope<>(
                "event-1",
                "betting.bet.placed.v1",
                "v1",
                Instant.parse("2025-01-01T10:15:35Z"),
                "corr-1",
                "wagering-service",
                payload
        );

        Message message = mapper.toMessage(envelope);
        assertTrue(message instanceof BetPlaced);
        BetPlaced betPlaced = (BetPlaced) message;

        assertEquals("bet-1", betPlaced.getBet().getBetId());
        assertEquals("ticket-1", betPlaced.getBet().getTicketId());
        assertEquals("pool-1", betPlaced.getPoolId());
        assertEquals("RETAIL_TERMINAL", betPlaced.getChannel().name());
        Money stake = betPlaced.getStakeAmount();
        assertEquals(12, stake.getUnits());
        assertEquals(340_000_000, stake.getNanos());
        assertEquals("HKD", stake.getCurrencyCode());
        assertEquals(com.zero.grpc.selection.v1.PoolType.POOL_WIN, betPlaced.getSelection().getPoolType());
    }

    @Test
    void mapsWalletCreditedPayload() {
        WalletCreditedData payload = new WalletCreditedData(
                "wallet-1",
                "account-1",
                "txn-123",
                BigDecimal.valueOf(5.50),
                BigDecimal.valueOf(210.75),
                "HKD",
                "bet-1",
                "DIVIDEND",
                Instant.parse("2025-01-02T09:00:00Z")
        );

        EventEnvelope<WalletCreditedData> envelope = new EventEnvelope<>(
                "event-2",
                "wallet.wallet.credited.v1",
                "v1",
                Instant.parse("2025-01-02T09:00:05Z"),
                "corr-2",
                "wallet-service",
                payload
        );

        Message message = mapper.toMessage(envelope);
        assertTrue(message instanceof WalletCredited);
        WalletCredited credited = (WalletCredited) message;

        assertEquals("wallet-1", credited.getWalletId());
        assertEquals("txn-123", credited.getTransactionId());
        assertEquals("DIVIDEND", credited.getReasonCode());
        assertEquals("HKD", credited.getAmount().getCurrencyCode());
        assertEquals(5, credited.getAmount().getUnits());
        assertEquals(500_000_000, credited.getAmount().getNanos());
    }

    @Test
    void mapsWalletCreditRequestedPayload() {
        WalletCreditRequestedData payload = new WalletCreditRequestedData(
                "req-42",
                "wallet-2",
                "account-2",
                BigDecimal.valueOf(42.35),
                "HKD",
                "bet-42",
                "SETTLEMENT_PAYOUT",
                Instant.parse("2025-01-03T12:00:00Z"),
                "corr-42"
        );

        EventEnvelope<WalletCreditRequestedData> envelope = new EventEnvelope<>(
                "event-3",
                "account.wallet.credit.requested.v1",
                "v1",
                Instant.parse("2025-01-03T12:00:05Z"),
                "bet-42",
                "settlement-service",
                payload
        );

        Message message = mapper.toMessage(envelope);
        assertTrue(message instanceof WalletCreditRequested);
        WalletCreditRequested creditRequested = (WalletCreditRequested) message;

        assertEquals("wallet-2", creditRequested.getWalletId());
        assertEquals("SETTLEMENT_PAYOUT", creditRequested.getReasonCode());
        assertEquals("HKD", creditRequested.getAmount().getCurrencyCode());
        assertEquals(42, creditRequested.getAmount().getUnits());
        assertEquals(350_000_000, creditRequested.getAmount().getNanos());
        assertEquals("req-42", creditRequested.getRequestId());
    }

    @Test
    void mapsWalletRefundRequestedPayload() {
        WalletRefundRequestedData payload = new WalletRefundRequestedData(
                "req-99",
                "wallet-3",
                "account-3",
                BigDecimal.valueOf(15.90),
                "USD",
                "bet-99",
                "SETTLEMENT_REFUND",
                Instant.parse("2025-01-04T08:45:00Z"),
                "corr-99"
        );

        EventEnvelope<WalletRefundRequestedData> envelope = new EventEnvelope<>(
                "event-4",
                "account.wallet.refund.requested.v1",
                "v1",
                Instant.parse("2025-01-04T08:45:05Z"),
                "bet-99",
                "settlement-service",
                payload
        );

        Message message = mapper.toMessage(envelope);
        assertTrue(message instanceof WalletRefundRequested);
        WalletRefundRequested refundRequested = (WalletRefundRequested) message;

        assertEquals("wallet-3", refundRequested.getWalletId());
        assertEquals("SETTLEMENT_REFUND", refundRequested.getReasonCode());
        assertEquals("USD", refundRequested.getAmount().getCurrencyCode());
        assertEquals(15, refundRequested.getAmount().getUnits());
        assertEquals(900_000_000, refundRequested.getAmount().getNanos());
        assertEquals("req-99", refundRequested.getRequestId());
    }
}
