package com.zero.wagering.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.application.schema.SchemaRegistryResolver;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.bets.BetRejectedReason;
import com.zero.common.domain.events.ticket.TicketUpdatedData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.wagering.domain.application.service.BetEntryCommand;
import com.zero.wagering.domain.application.service.BetPlacementSaga;
import com.zero.wagering.domain.application.service.BetPlacementSagaRepository;
import com.zero.wagering.domain.application.service.BetSelectionCommand;
import com.zero.wagering.domain.application.service.PlaceBetApplicationService;
import com.zero.wagering.domain.application.service.PoolAvailabilityService;
import com.zero.wagering.domain.application.service.PlaceBetCommand;
import com.zero.wagering.domain.application.service.PlaceBetResult;
import com.zero.wagering.domain.application.service.TicketRepository;
import com.zero.wagering.domain.application.service.TicketStatus;
import com.zero.wagering.domain.application.service.WageringTicket;
import org.junit.jupiter.api.Test;
import com.zero.wagering.application.WageringApplication;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = WageringApplication.class, properties = "spring.kafka.listener.auto-startup=false")
@ActiveProfiles("test")
@Transactional
@Import(WalletRefundFlowIntegrationTest.TestOverrides.class)
class WalletRefundFlowIntegrationTest {

    @Autowired
    private PlaceBetApplicationService placeBetApplicationService;

    @Autowired
    private BetPlacementSagaRepository sagaRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private WalletRefundedConsumer walletRefundedConsumer;

    @Autowired
    private BetRejectedConsumer betRejectedConsumer;

    @Autowired
    private RecordingKafkaEventPublisher recordingKafkaEventPublisher;

    @Test
    void walletRefundCompletionUpdatesTicketAndPublishesNotification() {
        PlaceBetCommand command = sampleCommand();
        PlaceBetResult result = placeBetApplicationService.placeBet(command);

        BetPlacementSaga saga = sagaRepository.findByTicketId(result.ticketId()).orElseThrow();

        BetRejectedData betRejected = new BetRejectedData(
                saga.betDescriptors().get(0).betId(),
                saga.ticketId(),
                saga.accountId(),
                saga.betDescriptors().get(0).poolId(),
                BetRejectedReason.POOL_CLOSED,
                "Pool closed",
                Instant.parse("2025-01-01T00:00:03Z")
        );

        EventEnvelope<BetRejectedData> betRejectedEnvelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "betting.bet.rejected.v1",
                "v1",
                Instant.parse("2025-01-01T00:00:04Z"),
                result.correlationId(),
                "pool-service",
                betRejected
        );

        betRejectedConsumer.onMessage(betRejectedEnvelope);

        WalletRefundedData walletRefunded = new WalletRefundedData(
                saga.walletId(),
                saga.accountId(),
                "txn-refund-1",
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(95),
                command.currency(),
                saga.ticketId(),
                "POOL_CLOSED",
                Instant.parse("2025-01-01T00:00:10Z")
        );

        EventEnvelope<WalletRefundedData> walletRefundedEnvelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "account.wallet.refunded.v1",
                "v1",
                Instant.parse("2025-01-01T00:00:11Z"),
                result.correlationId(),
                "wallet-service",
                walletRefunded
        );

        walletRefundedConsumer.onMessage(walletRefundedEnvelope);

        WageringTicket ticket = ticketRepository.findByTicketId(result.ticketId()).orElseThrow();
        assertThat(ticket.status()).isEqualTo(TicketStatus.REJECTED);
        assertThat(ticket.acceptedCount()).isZero();
        assertThat(ticket.rejectedCount()).isEqualTo(saga.betDescriptors().size());

        List<EventEnvelope<?>> ticketEvents = recordingKafkaEventPublisher.topicEvents(KafkaTopics.TICKET_EVENTS);
        assertThat(ticketEvents).isNotEmpty();

        Optional<EventEnvelope<?>> ticketUpdatedEnvelope = ticketEvents.stream()
                .filter(envelope -> "wagering.ticket.updated.v1".equals(envelope.eventType()))
                .findFirst();
        assertThat(ticketUpdatedEnvelope).isPresent();

        TicketUpdatedData payload = (TicketUpdatedData) ticketUpdatedEnvelope.orElseThrow().payload();
        assertThat(payload.ticketId()).isEqualTo(result.ticketId());
        assertThat(payload.status()).isEqualTo("REJECTED");
        assertThat(payload.refundAmount()).isEqualByComparingTo(BigDecimal.valueOf(5));
        assertThat(payload.currency()).isEqualTo(command.currency());
        assertThat(payload.reasonCode()).isEqualTo("POOL_CLOSED");

        List<EventEnvelope<?>> walletEvents = recordingKafkaEventPublisher.topicEvents(KafkaTopics.WALLET_COMMANDS);
        assertThat(walletEvents)
                .anyMatch(envelope -> "account.wallet.refund-requested.v1".equals(envelope.eventType()));
    }

    private PlaceBetCommand sampleCommand() {
        BetSelectionCommand selection = new BetSelectionCommand(
                com.zero.common.domain.bets.BetPoolType.WIN,
                com.zero.common.domain.bets.SelectionFormat.SIMPLE,
                List.of(0x1L),
                1,
                Map.of()
        );
        BetEntryCommand entry = new BetEntryCommand(
                null,
                "pool-1",
                BigDecimal.ONE,
                BigDecimal.valueOf(5),
                1,
                BigDecimal.valueOf(5),
                selection
        );
        return new PlaceBetCommand(
                null,
                "req-" + UUID.randomUUID(),
                null,
                "acct-integration",
                "RETAIL_TERMINAL",
                "HKD",
                List.of(entry)
        );
    }

    @TestConfiguration
    static class TestOverrides {

        @Bean
        @Primary
        RecordingKafkaEventPublisher recordingKafkaEventPublisher() {
            return new RecordingKafkaEventPublisher();
        }

        @Bean
        @Primary
        EnvelopeValidator testEnvelopeValidator() {
            return new EnvelopeValidator();
        }

        @Bean
        @Primary
        PayloadValidator testPayloadValidator() {
            return new NoopPayloadValidator();
        }

        @Bean
        @Primary
        PoolAvailabilityService poolAvailabilityService() {
            return PoolAvailabilityService.alwaysOpen();
        }
    }

    static class RecordingKafkaEventPublisher extends KafkaEventPublisher {

        private final List<String> topics = new ArrayList<>();
        private final List<EventEnvelope<?>> envelopes = new ArrayList<>();

        RecordingKafkaEventPublisher() {
            super(null, null);
        }

        @Override
        public <T> void publish(String topic, EventEnvelope<T> envelope) {
            topics.add(topic);
            envelopes.add(envelope);
        }

        List<EventEnvelope<?>> topicEvents(String topic) {
            List<EventEnvelope<?>> matching = new ArrayList<>();
            for (int i = 0; i < topics.size(); i++) {
                if (topics.get(i).equals(topic)) {
                    matching.add(envelopes.get(i));
                }
            }
            return matching;
        }
    }

    static class NoopPayloadValidator extends PayloadValidator {

        NoopPayloadValidator() {
            super(new SchemaRegistryResolver());
        }

        @Override
        public void validate(String schemaReference, Object payload) {
            // schema validation skipped in integration tests
        }
    }
}
