package com.zero.wagering.messaging;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetPlacementRequestedData;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;
import com.zero.common.domain.events.ticket.TicketIssuedData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.wagering.domain.application.service.BetPlacementSaga;
import com.zero.wagering.domain.application.service.BetPlacementSagaRepository;
import com.zero.wagering.domain.application.service.BetPlacementSagaStatus;
import com.zero.wagering.domain.application.service.PlaceBetApplicationService;
import com.zero.wagering.domain.application.service.TicketRepository;
import com.zero.wagering.domain.application.service.WageringEventGateway;
import com.zero.wagering.domain.core.BetDescriptor;
import com.zero.wagering.domain.core.BetPlacementRequest;
import com.zero.wagering.domain.core.BetPlacementResult;
import com.zero.wagering.domain.core.BetPlacementService;
import com.zero.wagering.domain.core.BetSelectionDescriptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class WalletRefundedConsumerTest {

    private RecordingSagaRepository sagaRepository;
    private RecordingPlaceBetApplicationService applicationService;
    private WalletRefundedConsumer consumer;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        sagaRepository = new RecordingSagaRepository();
        applicationService = new RecordingPlaceBetApplicationService(sagaRepository);
        objectMapper = JsonMapper.builder().findAndAddModules().build();
        consumer = new WalletRefundedConsumer(
                sagaRepository,
                applicationService,
                new JsonEventEnvelopeReader(objectMapper),
                new EnvelopeValidator(),
                new PayloadValidator() {
                    @Override
                    public <T> void validate(T payload) {
                        // no-op for unit tests
                    }
                }
        );
    }

    @Test
    void finalizesSagaWhenRefundEventArrives() throws Exception {
        BetPlacementSaga saga = sampleSaga();
        sagaRepository.save(saga);

        WalletRefundedData payload = new WalletRefundedData(
                "wallet-1",
                saga.accountId(),
                "txn-123",
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(95),
                "HKD",
                "refund:%s:%s".formatted(saga.ticketId(), saga.betDescriptors().get(0).betId()),
                "POOL_CLOSED",
                Instant.parse("2025-01-01T00:00:05Z")
        );

        EventEnvelope<WalletRefundedData> envelope = new EventEnvelope<>(
                "event-1",
                "account.wallet.refunded.v1",
                "v1",
                Instant.parse("2025-01-01T00:00:06Z"),
                "corr-1",
                "wallet-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        assertThat(applicationService.finalizeCalled).isTrue();
        assertThat(applicationService.lastSaga.ticketId()).isEqualTo(saga.ticketId());
        assertThat(payload.amount().compareTo(applicationService.lastRefund.amount())).isEqualTo(0);
        assertThat(payload.balanceAfter().compareTo(applicationService.lastRefund.balanceAfter())).isEqualTo(0);
        assertThat(applicationService.lastRefund.referenceId()).isEqualTo(payload.referenceId());
        assertThat(applicationService.lastRefund.reasonCode()).isEqualTo(payload.reasonCode());
    }

    @Test
    void finalizesSagaWhenRefundEventArrivesViaConnectJson() throws Exception {
        BetPlacementSaga saga = sampleSaga();
        sagaRepository.save(saga);

        WalletRefundedData payload = new WalletRefundedData(
                "wallet-1",
                saga.accountId(),
                "txn-123",
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(95),
                "HKD",
                "refund:%s:%s".formatted(saga.ticketId(), saga.betDescriptors().get(0).betId()),
                "POOL_CLOSED",
                Instant.parse("2025-01-01T00:00:05Z")
        );

        consumer.onMessage(walletRefundedOutboxPayload(payload, Instant.parse("2025-01-01T00:00:06Z"), "corr-1"));

        assertThat(applicationService.finalizeCalled).isTrue();
        assertThat(applicationService.lastSaga.ticketId()).isEqualTo(saga.ticketId());
    }

    private BetPlacementSaga sampleSaga() {
        BetSelectionDescriptor selectionDescriptor = new BetSelectionDescriptor(
                com.zero.common.domain.bets.BetPoolType.WIN,
                com.zero.common.domain.bets.SelectionFormat.SIMPLE,
                List.of(0x1L),
                1,
                Map.of()
        );
        BetDescriptor descriptor = new BetDescriptor(
                "bet-1",
                "pool-1",
                BigDecimal.ONE,
                BigDecimal.valueOf(5),
                1,
                BigDecimal.valueOf(5),
                selectionDescriptor
        );
        return new BetPlacementSaga(
                "request-1",
                "ticket-1",
                "corr-1",
                "acct-1",
                "wallet-1",
                "RETAIL_TERMINAL",
                "HKD",
                List.of(descriptor),
                BetPlacementSagaStatus.DEBIT_FAILED,
                BigDecimal.valueOf(5),
                Instant.parse("2025-01-01T00:00:00Z"),
                Instant.parse("2025-01-01T00:00:01Z"),
                null,
                "POOL_CLOSED"
        );
    }

    private byte[] walletRefundedOutboxPayload(WalletRefundedData payload, Instant occurredAt, String correlationId) throws Exception {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("eventId", "event-refund-1");
        root.put("eventType", "account.wallet.refunded.v1");
        root.put("eventVersion", "v1");
        root.put("occurredAt", occurredAt.toString());
        root.put("source", "wallet-service");
        root.set("payload", objectMapper.valueToTree(payload));
        root.put("correlationId", correlationId);
        root.put("producedAt", occurredAt.toString());
        root.put("partitionKey", correlationId);

        ObjectNode connectEnvelope = objectMapper.createObjectNode();
        connectEnvelope.set("schema", objectMapper.createObjectNode());
        connectEnvelope.set("payload", root);
        return objectMapper.writeValueAsBytes(connectEnvelope);
    }

    private static final class RecordingSagaRepository implements BetPlacementSagaRepository {

        private final Map<String, BetPlacementSaga> sagasByTicket = new HashMap<>();

        @Override
        public void save(BetPlacementSaga saga) {
            sagasByTicket.put(saga.ticketId(), saga);
        }

        @Override
        public Optional<BetPlacementSaga> findByRequestId(String requestId) {
            return Optional.empty();
        }

        @Override
        public Optional<BetPlacementSaga> findByTicketId(String ticketId) {
            return Optional.ofNullable(sagasByTicket.get(ticketId));
        }
    }

    private static final class RecordingPlaceBetApplicationService extends PlaceBetApplicationService {

        private boolean finalizeCalled;
        private BetPlacementSaga lastSaga;
        private WalletRefundedData lastRefund;

        RecordingPlaceBetApplicationService(BetPlacementSagaRepository sagaRepository) {
            super(new NoopBetPlacementService(), new NoopTicketRepository(), sagaRepository, new NoopEventGateway(), Clock.systemUTC());
        }

        @Override
        public void finalizeAfterWalletRefund(BetPlacementSaga saga, WalletRefundedData walletRefunded, Instant occurredAt) {
            this.finalizeCalled = true;
            this.lastSaga = saga;
            this.lastRefund = walletRefunded;
        }
    }

    private static final class NoopBetPlacementService implements BetPlacementService {

        @Override
        public BetPlacementResult placeTicket(BetPlacementRequest request) {
            return new BetPlacementResult(List.of());
        }
    }

    private static final class NoopTicketRepository implements TicketRepository {

        @Override
        public void save(com.zero.wagering.domain.application.service.WageringTicket ticket) {
        }

        @Override
        public Optional<com.zero.wagering.domain.application.service.WageringTicket> findByTicketId(String ticketId) {
            return Optional.empty();
        }

        @Override
        public Optional<com.zero.wagering.domain.application.service.WageringTicket> findByRequestId(String requestId) {
            return Optional.empty();
        }

        @Override
        public Optional<com.zero.wagering.domain.application.service.WageringTicket> findByCorrelationId(String correlationId) {
            return Optional.empty();
        }

        @Override
        public Optional<com.zero.wagering.domain.application.service.WageringTicket> findByBetId(String betId) {
            return Optional.empty();
        }

        @Override
        public java.util.List<com.zero.wagering.domain.application.service.WageringTicket> findByAccountId(String accountId, int page, int size) {
            return java.util.List.of();
        }

        @Override
        public long countByAccountId(String accountId) {
            return 0;
        }
    }

    private static final class NoopEventGateway implements WageringEventGateway {

        @Override
        public void publishBetRequested(EventEnvelope<BetPlacementRequestedData> envelope) {
        }

        @Override
        public void publishBetPlaced(EventEnvelope<BetPlacedData> envelope) {
        }

        @Override
        public void publishRollBetPlaced(EventEnvelope<Map<String, Object>> envelope) {
        }

        @Override
        public void publishPoolRegistrationRequested(EventEnvelope<PoolRegistrationRequestedData> envelope) {
        }

        @Override
        public void publishWalletDebitRequested(EventEnvelope<com.zero.common.domain.events.wallet.WalletDebitRequestedData> envelope) {
        }

        @Override
        public void publishWalletRefundRequested(EventEnvelope<com.zero.common.domain.events.wallet.WalletRefundRequestedData> envelope) {
        }

        @Override
        public void publishTicketIssued(EventEnvelope<TicketIssuedData> envelope) {
        }

        @Override
        public void publishTicketUpdated(EventEnvelope<com.zero.common.domain.events.ticket.TicketUpdatedData> envelope) {
        }
    }
}
