package com.zero.wagering.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetPlacementRequestedData;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import com.zero.common.domain.events.ticket.TicketIssuedData;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KafkaWageringEventGatewayTest {

    private final RecordingPublisher publisher = new RecordingPublisher();
    private final KafkaWageringEventGateway gateway = new KafkaWageringEventGateway(publisher);

    @Test
    void forwardsBetPlacedEnvelopeToKafkaTopic() {
        BetSelection selection = new BetSelection(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(0x1L),
                null,
                Map.of()
        );

        BetPlacedData payload = new BetPlacedData(
                "ticket-1",
                "bet-1",
                "acct-1",
                "pool-1",
                selection,
                BigDecimal.ONE,
                "HKD",
                "RETAIL_TERMINAL",
                "ACCEPTED",
                Instant.now()
        );

        EventEnvelope<BetPlacedData> envelope = new EventEnvelope<>(
                "event-1",
                "betting.bet.placed.v1",
                "v1",
                Instant.now(),
                "corr-1",
                "wagering-service",
                payload
        );

        gateway.publishBetPlaced(envelope);

        assertEquals(KafkaTopics.WAGERING_EVENTS, publisher.topic);
        assertEquals(envelope, publisher.envelope);
    }

    @Test
    void forwardsBetRequestedEnvelopeToBetTopic() {
        BetPlacementRequestedData payload = new BetPlacementRequestedData(
                "bet-req-1",
                "acct-1",
                "pool-1",
                BigDecimal.TEN,
                Instant.now()
        );
        EventEnvelope<BetPlacementRequestedData> envelope = new EventEnvelope<>(
                "event-req-1",
                "betting.bet.requested.v1",
                "v1",
                Instant.now(),
                "corr-req-1",
                "wagering-service",
                payload
        );

        gateway.publishBetRequested(envelope);

        assertEquals(KafkaTopics.WAGERING_EVENTS, publisher.topic);
        assertEquals(envelope, publisher.envelope);
    }

    @Test
    void forwardsWalletDebitRequestedEnvelopeToWalletTopic() {
        WalletDebitRequestedData payload = new WalletDebitRequestedData(
                "req-1",
                "wallet-1",
                "acct-1",
                BigDecimal.valueOf(12.5),
                "HKD",
                "ticket-1",
                "BET_STAKE",
                Instant.now(),
                "corr-wallet-1"
        );
        EventEnvelope<WalletDebitRequestedData> envelope = new EventEnvelope<>(
                "event-wallet-1",
                "account.wallet.debit-requested.v1",
                "v1",
                Instant.now(),
                "corr-wallet-1",
                "wagering-service",
                payload
        );

        gateway.publishWalletDebitRequested(envelope);

        assertEquals(KafkaTopics.WALLET_COMMANDS, publisher.topic);
        assertEquals(envelope, publisher.envelope);
    }

    @Test
    void forwardsWalletRefundRequestedEnvelopeToWalletTopic() {
        WalletRefundRequestedData payload = new WalletRefundRequestedData(
                "req-1",
                "wallet-1",
                "acct-1",
                BigDecimal.valueOf(12.5),
                "HKD",
                "ticket-1",
                "POOL_REJECTION",
                Instant.now(),
                "corr-wallet-2"
        );
        EventEnvelope<WalletRefundRequestedData> envelope = new EventEnvelope<>(
                "event-wallet-2",
                "account.wallet.refund-requested.v1",
                "v1",
                Instant.now(),
                "corr-wallet-2",
                "wagering-service",
                payload
        );

        gateway.publishWalletRefundRequested(envelope);

        assertEquals(KafkaTopics.WALLET_COMMANDS, publisher.topic);
        assertEquals(envelope, publisher.envelope);
    }

    @Test
    void forwardsTicketIssuedEnvelopeToTicketTopic() {
        BetSelection selection = new BetSelection(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(0x1L),
                1,
                Map.of()
        );
        TicketIssuedData.TicketBet bet = new TicketIssuedData.TicketBet(
                "bet-1",
                "pool-1",
                BetPoolType.WIN,
                BigDecimal.ONE,
                BigDecimal.ONE,
                1,
                BigDecimal.ONE,
                List.of(selection),
                Instant.now()
        );
        TicketIssuedData payload = new TicketIssuedData(
                "ticket-1",
                "acct-1",
                "ONLINE",
                "HKD",
                BigDecimal.ONE,
                Instant.now(),
                1,
                0,
                List.of(bet)
        );
        EventEnvelope<TicketIssuedData> envelope = new EventEnvelope<>(
                "event-ticket",
                "wagering.ticket-issued.v1",
                "v1",
                Instant.now(),
                "corr-ticket",
                "wagering-service",
                payload
        );

        gateway.publishTicketIssued(envelope);

        assertEquals(KafkaTopics.TICKET_EVENTS, publisher.topic);
        assertEquals(envelope, publisher.envelope);
    }

    private static final class RecordingPublisher extends KafkaEventPublisher {

        private String topic;
        private EventEnvelope<?> envelope;

        private RecordingPublisher() {
            super(null, null);
        }

        @Override
        public <T> void publish(String topic, EventEnvelope<T> envelope) {
            this.topic = topic;
            this.envelope = envelope;
        }
    }
}
