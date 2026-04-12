package com.zero.wagering.messaging;

import tools.jackson.databind.ObjectMapper;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.application.schema.SchemaRegistryResolver;
import com.zero.common.dataaccess.outbox.OutboxEventEntity;
import com.zero.common.dataaccess.outbox.OutboxEventRepository;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.bets.BetRejectedReason;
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
import com.zero.wagering.boot.WageringBootApplication;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        classes = WageringBootApplication.class,
        properties = {
                "spring.kafka.listener.auto-startup=false",
                "spring.main.allow-bean-definition-overriding=true"
        }
)
@ActiveProfiles({"test", "wallet-refund-flow-test"})
@Transactional
class WalletRefundFlowIntegrationTest {

    private static final ObjectMapper OBJECT_MAPPER = JsonMapper.builder().findAndAddModules().build();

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
    private OutboxEventRepository outboxEventRepository;

    @Test
    void walletRefundCompletionUpdatesTicketAndPublishesNotification() throws Exception {
        outboxEventRepository.deleteAll();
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

        betRejectedConsumer.onMessage(OBJECT_MAPPER.writeValueAsBytes(betRejectedEnvelope));
        String refundReferenceId = "refund:%s:%s".formatted(saga.ticketId(), saga.betDescriptors().get(0).betId());

        WalletRefundedData walletRefunded = new WalletRefundedData(
                saga.walletId(),
                saga.accountId(),
                "txn-refund-1",
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(95),
                command.currency(),
                refundReferenceId,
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

        walletRefundedConsumer.onMessage(OBJECT_MAPPER.writeValueAsBytes(walletRefundedEnvelope));

        WageringTicket ticket = ticketRepository.findByTicketId(result.ticketId()).orElseThrow();
        assertThat(ticket.status()).isEqualTo(TicketStatus.REJECTED);
        assertThat(ticket.acceptedCount()).isZero();
        assertThat(ticket.rejectedCount()).isEqualTo(saga.betDescriptors().size());

        List<OutboxEventEntity> outboxMessages = outboxEventRepository.findAll();
        assertThat(outboxMessages).isNotEmpty();

        Optional<OutboxEventEntity> ticketUpdatedEnvelope = outboxMessages.stream()
                .filter(message -> "wagering.ticket.updated.v1".equals(message.getEventType()))
                .findFirst();
        assertThat(ticketUpdatedEnvelope).isPresent();

        assertThat(ticketUpdatedEnvelope.orElseThrow().getTopic()).isEqualTo("zero.ticket.evt.v1");
        assertThat(ticketUpdatedEnvelope.orElseThrow().getPayload()).contains(result.ticketId());
        assertThat(ticketUpdatedEnvelope.orElseThrow().getPayload()).contains("\"status\":\"REJECTED\"");
        assertThat(ticketUpdatedEnvelope.orElseThrow().getPayload()).contains("\"refundAmount\":5");
        assertThat(ticketUpdatedEnvelope.orElseThrow().getPayload()).contains("\"currency\":\"" + command.currency() + "\"");
        assertThat(ticketUpdatedEnvelope.orElseThrow().getPayload()).contains("\"reasonCode\":\"POOL_CLOSED\"");

        assertThat(outboxMessages)
                .anyMatch(message -> "account.wallet.refund-requested.v1".equals(message.getEventType())
                        && "zero.wallet.cmd.v1".equals(message.getTopic())
                        && message.getPayload().contains(refundReferenceId));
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
    @Profile("wallet-refund-flow-test")
    static class IntegrationOverrides {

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

    static class NoopPayloadValidator extends PayloadValidator {

        NoopPayloadValidator() {
            super(new SchemaRegistryResolver());
        }

        @Override
        public <T> void validate(T payload) {
            // schema validation skipped in integration tests
        }
    }
}
