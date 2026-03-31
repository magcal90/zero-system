package com.zero.wagering.messaging;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletDebitFailedData;
import com.zero.common.domain.events.ticket.TicketIssuedData;
import com.zero.wagering.domain.application.service.BetPlacementSaga;
import com.zero.wagering.domain.application.service.BetPlacementSagaRepository;
import com.zero.wagering.domain.application.service.BetPlacementSagaStatus;
import com.zero.wagering.domain.application.service.PlaceBetApplicationService;
import com.zero.wagering.domain.application.service.TicketRepository;
import com.zero.wagering.domain.application.service.WageringEventGateway;
import com.zero.wagering.domain.core.BetDescriptor;
import com.zero.wagering.domain.core.BetSelectionDescriptor;
import com.zero.wagering.domain.core.BetPlacementResult;
import com.zero.wagering.domain.core.BetPlacementRequest;
import com.zero.wagering.domain.core.BetPlacementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WalletDebitFailedConsumerTest {

    private RecordingSagaRepository sagaRepository;
    private RecordingPlaceBetApplicationService applicationService;
    private WalletDebitFailedConsumer consumer;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        sagaRepository = new RecordingSagaRepository();
        applicationService = new RecordingPlaceBetApplicationService(sagaRepository);
        objectMapper = JsonMapper.builder().findAndAddModules().build();
        consumer = new WalletDebitFailedConsumer(
                sagaRepository,
                applicationService,
                new JsonEventEnvelopeReader(objectMapper),
                new EnvelopeValidator(),
                new PayloadValidator() {
                    @Override
                    public <T> void validate(T payload) {
                        // no-op for unit test
                    }
                }
        );
    }

    @Test
    void marksSagaAsFailedWhenWalletDebitFails() throws Exception {
        BetPlacementSaga saga = sampleSaga();
        sagaRepository.save(saga);

        WalletDebitFailedData payload = new WalletDebitFailedData(
                "wallet-1",
                BigDecimal.valueOf(12.5),
                saga.ticketId(),
                "INSUFFICIENT_FUNDS"
        );
        EventEnvelope<WalletDebitFailedData> envelope = new EventEnvelope<>(
                "event-failed-1",
                "account.wallet.debit-failed.v1",
                "v1",
                Instant.parse("2025-01-01T00:00:02Z"),
                "corr-failed-1",
                "wallet-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        assertTrue(applicationService.failureCalled);
        assertEquals("INSUFFICIENT_FUNDS", applicationService.lastReason);
    }

    @Test
    void marksSagaAsFailedWhenWalletDebitFailsViaJsonOutbox() throws Exception {
        BetPlacementSaga saga = sampleSaga();
        sagaRepository.save(saga);

        WalletDebitFailedData payload = new WalletDebitFailedData(
                "wallet-1",
                BigDecimal.valueOf(12.5),
                saga.ticketId(),
                "INSUFFICIENT_FUNDS"
        );
        consumer.onMessage(walletDebitFailedOutboxPayload(payload, Instant.parse("2025-01-01T00:00:02Z"), "corr-failed-1"));

        assertTrue(applicationService.failureCalled);
        assertEquals("INSUFFICIENT_FUNDS", applicationService.lastReason);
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
                BetPlacementSagaStatus.DEBIT_REQUESTED,
                BigDecimal.valueOf(5),
                Instant.parse("2025-01-01T00:00:00Z"),
                Instant.parse("2025-01-01T00:00:00Z"),
                null,
                null
        );
    }

    private byte[] walletDebitFailedOutboxPayload(WalletDebitFailedData payload, Instant occurredAt, String correlationId) throws Exception {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("eventId", "event-failed-1");
        root.put("eventType", "account.wallet.debit-failed.v1");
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

        private final Map<String, BetPlacementSaga> sagasByRequest = new HashMap<>();
        private final Map<String, BetPlacementSaga> sagasByTicket = new HashMap<>();

        @Override
        public void save(BetPlacementSaga saga) {
            sagasByRequest.put(saga.requestId(), saga);
            sagasByTicket.put(saga.ticketId(), saga);
        }

        @Override
        public Optional<BetPlacementSaga> findByRequestId(String requestId) {
            return Optional.ofNullable(sagasByRequest.get(requestId));
        }

        @Override
        public Optional<BetPlacementSaga> findByTicketId(String ticketId) {
            return Optional.ofNullable(sagasByTicket.get(ticketId));
        }
    }

    private static final class RecordingPlaceBetApplicationService extends PlaceBetApplicationService {

        private boolean failureCalled;
        private String lastReason;

        RecordingPlaceBetApplicationService(BetPlacementSagaRepository sagaRepository) {
            super(new NoopBetPlacementService(), new NoopTicketRepository(), sagaRepository, new NoopEventGateway(), Clock.systemUTC());
        }

        @Override
        public void markBetFailed(BetPlacementSaga saga, Instant occurredAt, String reason) {
            this.failureCalled = true;
            this.lastReason = reason;
        }
    }

    private static final class NoopBetPlacementService implements BetPlacementService {

        @Override
        public BetPlacementResult placeTicket(BetPlacementRequest request) {
            return new BetPlacementResult(new ArrayList<>());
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
        public void publishBetRequested(EventEnvelope<com.zero.common.domain.events.bets.BetPlacementRequestedData> envelope) {
        }

        @Override
        public void publishBetPlaced(EventEnvelope<com.zero.common.domain.events.bets.BetPlacedData> envelope) {
        }

        @Override
        public void publishRollBetPlaced(EventEnvelope<Map<String, Object>> envelope) {
        }

        @Override
        public void publishPoolRegistrationRequested(EventEnvelope<com.zero.common.domain.events.bets.PoolRegistrationRequestedData> envelope) {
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
