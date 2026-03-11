package com.zero.wagering.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetPlacementRequestedData;
import com.zero.common.domain.events.ticket.TicketIssuedData;
import com.zero.common.domain.events.ticket.TicketUpdatedData;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import com.zero.infrastructure.outbox.OutboxMessageWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class OutboxPublishingWageringEventGatewayTest {

    private RecordingOutboxWriter outboxWriter;
    private RecordingKafkaEventPublisher kafkaEventPublisher;
    private OutboxPublishingWageringEventGateway gateway;

    @BeforeEach
    void setUp() {
        outboxWriter = new RecordingOutboxWriter();
        kafkaEventPublisher = new RecordingKafkaEventPublisher();
        gateway = new OutboxPublishingWageringEventGateway(outboxWriter, kafkaEventPublisher);
    }

    @Test
    void persistsBetPlacedEvents() {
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
                Instant.parse("2025-01-01T00:00:00Z")
        );

        EventEnvelope<BetPlacedData> envelope = new EventEnvelope<>(
                "event-1",
                "betting.bet.placed.v1",
                "v1",
                Instant.parse("2025-01-01T00:00:00Z"),
                "corr-1",
                "wagering-service",
                payload
        );

        gateway.publishBetPlaced(envelope);

        verifyPersisted(KafkaTopics.WAGERING_EVENTS, "bet-1", envelope);
    }

    @Test
    void persistsBetRequestedEvents() {
        BetPlacementRequestedData payload = new BetPlacementRequestedData(
                "bet-req-1",
                "acct-1",
                "pool-1",
                BigDecimal.TEN,
                Instant.parse("2025-01-01T00:00:00Z")
        );
        EventEnvelope<BetPlacementRequestedData> envelope = new EventEnvelope<>(
                "event-req-1",
                "betting.bet.requested.v1",
                "v1",
                Instant.parse("2025-01-01T00:00:00Z"),
                "corr-req-1",
                "wagering-service",
                payload
        );

        gateway.publishBetRequested(envelope);

        verifyPersisted(KafkaTopics.WAGERING_EVENTS, "bet-req-1", envelope);
    }

    @Test
    void persistsWalletDebitRequestedEvents() {
        WalletDebitRequestedData payload = new WalletDebitRequestedData(
                "req-1",
                "wallet-1",
                "acct-1",
                BigDecimal.valueOf(12.5),
                "HKD",
                "ticket-1",
                "BET_STAKE",
                Instant.parse("2025-01-01T00:00:00Z"),
                "corr-wallet-1"
        );
        EventEnvelope<WalletDebitRequestedData> envelope = new EventEnvelope<>(
                "event-wallet-1",
                "account.wallet.debit-requested.v1",
                "v1",
                Instant.parse("2025-01-01T00:00:00Z"),
                "corr-wallet-1",
                "wagering-service",
                payload
        );

        gateway.publishWalletDebitRequested(envelope);

        verifyPersisted(KafkaTopics.WALLET_COMMANDS, "wallet-1", envelope);
    }

    @Test
    void persistsWalletRefundRequestedEvents() {
        WalletRefundRequestedData payload = new WalletRefundRequestedData(
                "req-1",
                "wallet-1",
                "acct-1",
                BigDecimal.valueOf(12.5),
                "HKD",
                "ticket-1",
                "POOL_REJECTION",
                Instant.parse("2025-01-01T00:00:00Z"),
                "corr-wallet-2"
        );
        EventEnvelope<WalletRefundRequestedData> envelope = new EventEnvelope<>(
                "event-wallet-2",
                "account.wallet.refund-requested.v1",
                "v1",
                Instant.parse("2025-01-01T00:00:00Z"),
                "corr-wallet-2",
                "wagering-service",
                payload
        );

        gateway.publishWalletRefundRequested(envelope);

        verifyPersisted(KafkaTopics.WALLET_COMMANDS, "wallet-1", envelope);
    }

    @Test
    void persistsTicketIssuedEvents() {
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
                Instant.parse("2025-01-01T00:00:00Z")
        );
        TicketIssuedData payload = new TicketIssuedData(
                "ticket-1",
                "acct-1",
                "ONLINE",
                "HKD",
                BigDecimal.ONE,
                Instant.parse("2025-01-01T00:00:00Z"),
                1,
                0,
                List.of(bet)
        );
        EventEnvelope<TicketIssuedData> envelope = new EventEnvelope<>(
                "event-ticket",
                "wagering.ticket-issued.v1",
                "v1",
                Instant.parse("2025-01-01T00:00:00Z"),
                "corr-ticket",
                "wagering-service",
                payload
        );

        gateway.publishTicketIssued(envelope);

        verifyPersisted(KafkaTopics.TICKET_EVENTS, "ticket-1", envelope);
    }

    @Test
    void persistsTicketUpdatedEvents() {
        TicketUpdatedData payload = new TicketUpdatedData(
                "ticket-2",
                "acct-1",
                "REJECTED",
                BigDecimal.valueOf(5),
                "HKD",
                Instant.parse("2025-01-01T00:01:00Z"),
                "POOL_CLOSED"
        );
        EventEnvelope<TicketUpdatedData> envelope = new EventEnvelope<>(
                "event-ticket-updated",
                "wagering.ticket.updated.v1",
                "v1",
                Instant.parse("2025-01-01T00:01:00Z"),
                "corr-ticket-updated",
                "wagering-service",
                payload
        );

        gateway.publishTicketUpdated(envelope);

        verifyPersisted(KafkaTopics.TICKET_EVENTS, "ticket-2", envelope);
    }

    private void verifyPersisted(String aggregateType, String aggregateId, EventEnvelope<?> envelope) {
        assertThat(outboxWriter.aggregateType).isEqualTo(aggregateType);
        assertThat(outboxWriter.aggregateId).isEqualTo(aggregateId);
        assertThat(outboxWriter.envelope).isSameAs(envelope);
        assertThat(kafkaEventPublisher.topic).isEqualTo(aggregateType);
        assertThat(kafkaEventPublisher.envelope).isSameAs(envelope);
    }

    private static final class RecordingOutboxWriter extends OutboxMessageWriter {
        private String aggregateType;
        private String aggregateId;
        private EventEnvelope<?> envelope;

        private RecordingOutboxWriter() {
            super(null, null);
        }

        @Override
        public void persist(String aggregateType, String aggregateId, EventEnvelope<?> envelope) {
            this.aggregateType = aggregateType;
            this.aggregateId = aggregateId;
            this.envelope = envelope;
        }
    }

    private static final class RecordingKafkaEventPublisher extends KafkaEventPublisher {
        private String topic;
        private EventEnvelope<?> envelope;

        private RecordingKafkaEventPublisher() {
            super(null, null);
        }

        @Override
        public <T> void publish(String topic, EventEnvelope<T> envelope) {
            this.topic = topic;
            this.envelope = envelope;
        }
    }
}
