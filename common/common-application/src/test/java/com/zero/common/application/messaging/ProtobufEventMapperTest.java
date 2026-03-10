package com.zero.common.application.messaging;

import com.google.protobuf.Message;
import com.google.type.Money;
import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;
import com.zero.common.domain.events.pool.PoolActivatedData;
import com.zero.common.domain.events.pool.PoolCancelledData;
import com.zero.common.domain.events.pool.PoolRegisterAcceptedData;
import com.zero.common.domain.events.pool.PoolRegisterAcceptedData.SelectionStake;
import com.zero.common.domain.events.pool.PoolRegisterRejectedData;
import com.zero.common.domain.events.pool.PoolTotalsUpdatedData;
import com.zero.common.domain.events.race.RaceCancelledData;
import com.zero.common.domain.events.race.RaceCreatedData;
import com.zero.common.domain.events.wallet.WalletCreditedData;
import com.zero.common.domain.events.wallet.WalletCreditRequestedData;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import com.zero.common.domain.events.settlement.BetAdjustmentComputedData;
import com.zero.common.domain.events.settlement.BetAdjustmentReason;
import com.zero.common.domain.events.settlement.LegSettledData;
import com.zero.common.domain.events.settlement.LegSettlementOutcome;
import com.zero.common.domain.events.ticket.TicketIssuedData;
import com.zero.common.domain.events.ticket.TicketUpdatedData;
import com.zero.events.bet.v1.BetPlaced;
import com.zero.events.bet.v1.BetRegistered;
import com.zero.events.pool.v1.PoolActivated;
import com.zero.events.pool.v1.PoolCancelled;
import com.zero.events.pool.v1.PoolRegisterAccepted;
import com.zero.events.pool.v1.PoolRegisterRejected;
import com.zero.events.pool.v1.PoolRegisterRequested;
import com.zero.events.pool.v1.PoolTotalsUpdated;
import com.zero.events.race.v1.RaceCancelled;
import com.zero.events.race.v1.RaceCreated;
import com.zero.events.settlement.v1.LegOutcome;
import com.zero.events.settlement.v1.LegSettled;
import com.zero.events.settlement.v1.BetAdjustmentComputed;
import com.zero.events.ticket.v1.TicketIssued;
import com.zero.events.ticket.v1.TicketUpdated;
import com.zero.events.wallet.v1.WalletCredited;
import com.zero.events.wallet.v1.WalletCreditRequested;
import com.zero.events.wallet.v1.WalletRefundRequested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
        assertEquals(com.zero.selection.v1.PoolType.POOL_WIN, betPlaced.getSelection().getPoolType());
    }

    @Test
    void mapsBetRegisteredPayload() {
        BetRegisteredData payload = new BetRegisteredData(
                "bet-999",
                "ticket-999",
                "pool-77",
                "account-42",
                BigDecimal.valueOf(18.25),
                4,
                BigDecimal.valueOf(2500.75),
                BigDecimal.valueOf(640.30),
                "HKD",
                Instant.parse("2025-01-01T12:00:10Z")
        );

        EventEnvelope<BetRegisteredData> envelope = new EventEnvelope<>(
                "event-registered-1",
                "bet.registered.v1",
                "v1",
                Instant.parse("2025-01-01T12:00:11Z"),
                "corr-registered",
                "pool-service",
                payload
        );

        Message message = mapper.toMessage(envelope);
        assertTrue(message instanceof BetRegistered);
        BetRegistered betRegistered = (BetRegistered) message;

        assertEquals("pool-77", betRegistered.getPoolId());
        assertEquals("account-42", betRegistered.getAccountId());
        assertEquals(4, betRegistered.getSelectionIndex());
        assertEquals("ticket-999", betRegistered.getBet().getTicketId());
        assertEquals("bet-999", betRegistered.getBet().getBetId());
        assertEquals("HKD", betRegistered.getStakeAmount().getCurrencyCode());
        assertEquals(18, betRegistered.getStakeAmount().getUnits());
        assertEquals(250_000_000, betRegistered.getStakeAmount().getNanos());
        assertEquals("HKD", betRegistered.getPoolTotal().getCurrencyCode());
        assertEquals("HKD", betRegistered.getSelectionTotal().getCurrencyCode());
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
    void mapsLegSettledPayload() {
        LegSettledData payload = new LegSettledData(
                "workflow-123",
                "bet-321",
                "ticket-654",
                "pool-11",
                "race-22",
                2,
                LegSettlementOutcome.WIN,
                BigDecimal.valueOf(15.50),
                BigDecimal.valueOf(31.75),
                BigDecimal.ZERO,
                "HKD",
                false,
                Instant.parse("2025-02-02T10:30:00Z"),
                "Leg advanced"
        );

        EventEnvelope<LegSettledData> envelope = new EventEnvelope<>(
                "event-leg-1",
                "rollbet.leg.settled.v1",
                "v1",
                Instant.parse("2025-02-02T10:30:01Z"),
                "corr-leg-1",
                "settlement-service",
                payload
        );

        Message message = mapper.toMessage(envelope);
        assertTrue(message instanceof LegSettled);
        LegSettled legSettled = (LegSettled) message;

        assertEquals("workflow-123", legSettled.getWorkflowId());
        assertEquals("bet-321", legSettled.getBet().getBetId());
        assertEquals("ticket-654", legSettled.getBet().getTicketId());
        assertEquals("pool-11", legSettled.getPoolId());
        assertEquals("race-22", legSettled.getRaceId());
        assertEquals(2, legSettled.getLegNumber());
        assertEquals(LegOutcome.LEG_OUTCOME_WIN, legSettled.getOutcome());
        assertEquals("HKD", legSettled.getCarryForwardAmount().getCurrencyCode());
        assertEquals(15, legSettled.getCarryForwardAmount().getUnits());
        assertEquals(500_000_000, legSettled.getCarryForwardAmount().getNanos());
        assertEquals(31, legSettled.getPayoutAmount().getUnits());
        assertEquals(750_000_000, legSettled.getPayoutAmount().getNanos());
        assertEquals("Leg advanced", legSettled.getRemarks());
        assertTrue(legSettled.hasSettledAt());
        assertFalse(legSettled.getFinalLeg());
    }

    @Test
    void mapsBetAdjustmentComputedPayload() {
        BetAdjustmentComputedData payload = new BetAdjustmentComputedData(
                "bet-7",
                "ticket-7",
                "account-7",
                "race-7",
                "pool-7",
                1,
                2,
                BigDecimal.valueOf(20.00),
                BigDecimal.valueOf(15.50),
                BigDecimal.valueOf(-4.50),
                BetAdjustmentReason.RESULT_RECTIFIED,
                Instant.parse("2025-02-03T10:30:00Z"),
                "HKD",
                "WALLET_ACCOUNT",
                "RECTIFIABLE"
        );

        EventEnvelope<BetAdjustmentComputedData> envelope = new EventEnvelope<>(
                "event-adjustment-1",
                "bet-adjustment.computed.v1",
                "v1",
                Instant.parse("2025-02-03T10:30:01Z"),
                "corr-adjustment-1",
                "settlement-service",
                payload
        );

        Message message = mapper.toMessage(envelope);
        assertTrue(message instanceof BetAdjustmentComputed);
        BetAdjustmentComputed adjustment = (BetAdjustmentComputed) message;
        assertEquals("bet-7", adjustment.getBetId());
        assertEquals("pool-7", adjustment.getPoolId());
        assertEquals(1, adjustment.getFromDividendVersion());
        assertEquals(2, adjustment.getToDividendVersion());
        assertEquals(BetAdjustmentComputed.AdjustmentReason.RESULT_RECTIFIED, adjustment.getReason());
        assertEquals(-4, adjustment.getDelta().getUnits());
        assertEquals(-500_000_000, adjustment.getDelta().getNanos());
        assertEquals("WALLET_ACCOUNT", adjustment.getPayoutChannel());
        assertEquals("RECTIFIABLE", adjustment.getBettorFinality());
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

    @Test
    void mapsPoolRegisterRequestedPayload() {
        PoolRegistrationRequestedData payload = new PoolRegistrationRequestedData(
                "ticket-500",
                "bet-500",
                "account-77",
                "pool-9",
                "race-3",
                BetPoolType.WIN,
                List.of(new BetSelection(BetPoolType.WIN, SelectionFormat.SIMPLE, List.of(0x3L))),
                BigDecimal.valueOf(2),
                BigDecimal.valueOf(0.5),
                4,
                BigDecimal.valueOf(8),
                "ONLINE_APP",
                "SGD",
                Instant.parse("2025-01-05T12:00:00Z")
        );
        EventEnvelope<PoolRegistrationRequestedData> envelope = new EventEnvelope<>(
                "event-5",
                "pool.register.requested.v1",
                "v1",
                Instant.parse("2025-01-05T12:00:01Z"),
                "bet-500",
                "wagering-service",
                payload
        );

        Message message = mapper.toMessage(envelope);
        assertTrue(message instanceof PoolRegisterRequested);
        PoolRegisterRequested requested = (PoolRegisterRequested) message;
        assertEquals("ticket-500", requested.getBet().getTicketId());
        assertEquals("bet-500", requested.getBet().getBetId());
        assertEquals("pool-9", requested.getPoolId());
        assertEquals("race-3", requested.getRaceId());
        assertEquals("WIN", requested.getProductType());
        assertEquals("ONLINE_APP", requested.getChannel().name());
        assertEquals("0.5", requested.getBetUnit());
        assertEquals(4, requested.getCombinationsCount());
        assertEquals("SGD", requested.getTotalStake().getCurrencyCode());
        assertEquals(8, requested.getTotalStake().getUnits());
        assertEquals(1, requested.getSelectionsCount());
    }

    @Test
    void mapsPoolRegisterAcceptedPayload() {
        PoolRegisterAcceptedData payload = new PoolRegisterAcceptedData(
                "bet-700",
                "ticket-700",
                "pool-77",
                "WIN",
                "account-9",
                "HKD",
                2,
                BigDecimal.valueOf(12.50),
                BigDecimal.valueOf(2500.10),
                BigDecimal.valueOf(2325.20),
                Instant.parse("2025-01-06T08:00:00Z"),
                List.of(new SelectionStake("0x1", BigDecimal.valueOf(600.25)))
        );
        EventEnvelope<PoolRegisterAcceptedData> envelope = new EventEnvelope<>(
                "event-6",
                "pool.register.accepted.v1",
                "v1",
                Instant.parse("2025-01-06T08:00:01Z"),
                "bet-700",
                "pool-service",
                payload
        );

        Message message = mapper.toMessage(envelope);
        assertTrue(message instanceof PoolRegisterAccepted);
        PoolRegisterAccepted accepted = (PoolRegisterAccepted) message;
        assertEquals("WIN", accepted.getPoolType());
        assertEquals("ticket-700", accepted.getBet().getTicketId());
        assertEquals(2, accepted.getSelectionIndex());
        assertEquals("account-9", accepted.getAccountId());
        assertEquals("HKD", accepted.getTotalStake().getCurrencyCode());
        assertEquals(12, accepted.getTotalStake().getUnits());
        assertEquals(500_000_000, accepted.getTotalStake().getNanos());
        assertEquals(1, accepted.getTopSelectionsCount());
        assertEquals("0x1", accepted.getTopSelections(0).getSelectionKey());
    }

    @Test
    void mapsPoolRegisterRejectedPayload() {
        PoolRegisterRejectedData payload = new PoolRegisterRejectedData(
                "bet-900",
                "ticket-900",
                "pool-90",
                "ERR_POOL_CLOSED",
                "Pool closed",
                Instant.parse("2025-01-07T10:00:00Z")
        );
        EventEnvelope<PoolRegisterRejectedData> envelope = new EventEnvelope<>(
                "event-7",
                "pool.register.rejected.v1",
                "v1",
                Instant.parse("2025-01-07T10:00:01Z"),
                "bet-900",
                "pool-service",
                payload
        );

        Message message = mapper.toMessage(envelope);
        assertTrue(message instanceof PoolRegisterRejected);
        PoolRegisterRejected rejected = (PoolRegisterRejected) message;
        assertEquals("ERR_POOL_CLOSED", rejected.getReasonCode());
        assertEquals("Pool closed", rejected.getDescription());
        assertEquals("pool-90", rejected.getPoolId());
    }

    @Test
    void mapsPoolTotalsUpdatedPayload() {
        PoolTotalsUpdatedData payload = new PoolTotalsUpdatedData(
                "pool-55",
                "WIN",
                BigDecimal.valueOf(5000.75),
                BigDecimal.valueOf(4650.25),
                Map.of("0x1", BigDecimal.valueOf(1200.10)),
                "SGD",
                Instant.parse("2025-01-08T11:00:00Z")
        );
        EventEnvelope<PoolTotalsUpdatedData> envelope = new EventEnvelope<>(
                "event-8",
                "pool.totals.updated.v1",
                "v1",
                Instant.parse("2025-01-08T11:00:01Z"),
                "bet-1",
                "pool-service",
                payload
        );

        Message message = mapper.toMessage(envelope);
        assertTrue(message instanceof PoolTotalsUpdated);
        PoolTotalsUpdated totals = (PoolTotalsUpdated) message;
        assertEquals("pool-55", totals.getPoolId());
        assertEquals("WIN", totals.getPoolType());
        assertEquals(1, totals.getSelectionTotalsCount());
        assertEquals("SGD", totals.getSelectionTotalsOrThrow("0x1").getCurrencyCode());
    }

    @Test
    void mapsRaceCreatedPayload() {
        RaceCreatedData payload = new RaceCreatedData(
                "race-100",
                "meeting-200",
                3,
                Instant.parse("2025-05-01T04:00:00Z"),
                "International Meeting",
                "Kranji",
                Instant.parse("2025-04-30T10:00:00Z")
        );
        EventEnvelope<RaceCreatedData> envelope = new EventEnvelope<>(
                "evt-race-created",
                "race.created.v1",
                "v1",
                Instant.parse("2025-04-30T10:00:00Z"),
                "race-100",
                "event-service",
                payload
        );

        Message message = mapper.toMessage(envelope);
        assertTrue(message instanceof RaceCreated);
        RaceCreated created = (RaceCreated) message;
        assertEquals("race-100", created.getRaceId());
        assertEquals("meeting-200", created.getMeetingId());
        assertEquals(3, created.getRaceNumber());
        assertEquals("International Meeting", created.getMeetingName());
    }

    @Test
    void mapsRaceCancelledPayload() {
        RaceCancelledData payload = new RaceCancelledData(
                "race-200",
                "meeting-900",
                8,
                "WEATHER",
                Instant.parse("2025-06-01T02:30:00Z")
        );
        EventEnvelope<RaceCancelledData> envelope = new EventEnvelope<>(
                "evt-race-cancelled",
                "race.abandoned.v1",
                "v1",
                Instant.parse("2025-06-01T02:30:00Z"),
                "race-200",
                "event-service",
                payload
        );

        Message message = mapper.toMessage(envelope);
        assertTrue(message instanceof RaceCancelled);
        RaceCancelled cancelled = (RaceCancelled) message;
        assertEquals("race-200", cancelled.getRaceId());
        assertEquals("meeting-900", cancelled.getMeetingId());
        assertEquals("WEATHER", cancelled.getReason());
    }

    @Test
    void mapsPoolActivatedPayload() {
        PoolActivatedData payload = new PoolActivatedData(
                "pool-100",
                "race-200",
                "WIN",
                Instant.parse("2025-01-09T10:00:00Z")
        );
        EventEnvelope<PoolActivatedData> envelope = new EventEnvelope<>(
                "event-9",
                "pool.activated.v1",
                "v1",
                Instant.parse("2025-01-09T10:00:01Z"),
                "bet-2",
                "event-service",
                payload
        );

        Message message = mapper.toMessage(envelope);
        assertTrue(message instanceof PoolActivated);
        PoolActivated activated = (PoolActivated) message;
        assertEquals("pool-100", activated.getPoolId());
        assertEquals("race-200", activated.getRaceId());
        assertEquals("WIN", activated.getPoolCode());
        assertEquals(Instant.parse("2025-01-09T10:00:00Z").getEpochSecond(), activated.getActivatedAt().getSeconds());
    }

    @Test
    void mapsPoolCancelledPayload() {
        PoolCancelledData payload = new PoolCancelledData(
                "pool-101",
                "race-201",
                "TRIO",
                "Weather",
                Instant.parse("2025-01-10T08:30:00Z")
        );
        EventEnvelope<PoolCancelledData> envelope = new EventEnvelope<>(
                "event-10",
                "pool.cancelled.v1",
                "v1",
                Instant.parse("2025-01-10T08:30:05Z"),
                "bet-3",
                "event-service",
                payload
        );

        Message message = mapper.toMessage(envelope);
        assertTrue(message instanceof PoolCancelled);
        PoolCancelled cancelled = (PoolCancelled) message;
        assertEquals("pool-101", cancelled.getPoolId());
        assertEquals("race-201", cancelled.getRaceId());
        assertEquals("TRIO", cancelled.getPoolCode());
        assertEquals("Weather", cancelled.getReason());
        assertEquals(Instant.parse("2025-01-10T08:30:00Z").getEpochSecond(), cancelled.getCancelledAt().getSeconds());
    }

    @Test
    void mapsTicketIssuedPayload() {
        BetSelection selection = new BetSelection(BetPoolType.WIN, SelectionFormat.SIMPLE, List.of(0x1L));
        TicketIssuedData.TicketBet ticketBet = new TicketIssuedData.TicketBet(
                "bet-1",
                "pool-1",
                BetPoolType.WIN,
                BigDecimal.ONE,
                BigDecimal.valueOf(5),
                1,
                BigDecimal.valueOf(5),
                List.of(selection),
                Instant.parse("2025-01-05T10:00:00Z")
        );
        TicketIssuedData payload = new TicketIssuedData(
                "ticket-55",
                "acct-55",
                "ONLINE",
                "HKD",
                BigDecimal.valueOf(5),
                Instant.parse("2025-01-05T10:00:01Z"),
                1,
                0,
                List.of(ticketBet)
        );

        EventEnvelope<TicketIssuedData> envelope = new EventEnvelope<>(
                "event-ticket-issued",
                "wagering.ticket-issued.v1",
                "v1",
                Instant.parse("2025-01-05T10:00:02Z"),
                "corr-ticket",
                "wagering-service",
                payload
        );

        Message message = mapper.toMessage(envelope);
        assertTrue(message instanceof TicketIssued);
        TicketIssued ticketIssued = (TicketIssued) message;

        assertEquals("ticket-55", ticketIssued.getTicketId());
        assertEquals("acct-55", ticketIssued.getAccountId());
        assertEquals(1, ticketIssued.getAcceptedCount());
        assertEquals("ONLINE_APP", ticketIssued.getChannel().name());
        assertEquals("HKD", ticketIssued.getCurrency());
        assertEquals("bet-1", ticketIssued.getBets(0).getBetId());
        assertEquals("pool-1", ticketIssued.getBets(0).getPoolId());
        assertEquals("WIN", ticketIssued.getBets(0).getProduct());
        assertEquals("1", ticketIssued.getBets(0).getBetUnit());
        assertEquals(5, ticketIssued.getBets(0).getTotalStake().getUnits());
    }

    @Test
    void mapsTicketUpdatedPayload() {
        TicketUpdatedData payload = new TicketUpdatedData(
                "ticket-77",
                "acct-77",
                "REFUNDED",
                BigDecimal.valueOf(12.50),
                "HKD",
                Instant.parse("2025-01-06T08:00:00Z"),
                "POOL_CLOSED"
        );

        EventEnvelope<TicketUpdatedData> envelope = new EventEnvelope<>(
                "event-ticket-updated",
                "wagering.ticket.updated.v1",
                "v1",
                Instant.parse("2025-01-06T08:00:01Z"),
                "corr-ticket",
                "wagering-service",
                payload
        );

        Message message = mapper.toMessage(envelope);
        assertTrue(message instanceof TicketUpdated);
        TicketUpdated ticketUpdated = (TicketUpdated) message;

        assertEquals("ticket-77", ticketUpdated.getTicketId());
        assertEquals("acct-77", ticketUpdated.getAccountId());
        assertEquals("REFUNDED", ticketUpdated.getStatus());
        assertEquals("POOL_CLOSED", ticketUpdated.getReasonCode());
        assertEquals("HKD", ticketUpdated.getRefundAmount().getCurrencyCode());
        assertEquals(12, ticketUpdated.getRefundAmount().getUnits());
    }
}
