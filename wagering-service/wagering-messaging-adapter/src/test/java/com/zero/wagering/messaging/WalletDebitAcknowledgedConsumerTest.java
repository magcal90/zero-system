package com.zero.wagering.messaging;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetPlacementRequestedData;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;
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

import static org.assertj.core.api.Assertions.assertThat;

class WalletDebitAcknowledgedConsumerTest {

    private RecordingSagaRepository sagaRepository;
    private RecordingPlaceBetApplicationService applicationService;
    private WalletDebitAcknowledgedConsumer consumer;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        sagaRepository = new RecordingSagaRepository();
        applicationService = new RecordingPlaceBetApplicationService(sagaRepository);
        objectMapper = JsonMapper.builder().findAndAddModules().build();
        consumer = new WalletDebitAcknowledgedConsumer(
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
    void completesSagaWhenWalletDebitAcknowledged() throws Exception {
        BetPlacementSaga saga = sampleSaga();
        sagaRepository.save(saga);

        WalletDebitedData payload = new WalletDebitedData(
                "wallet-1",
                "acct-1",
                "txn-1",
                BigDecimal.valueOf(12.5),
                BigDecimal.valueOf(87.5),
                "HKD",
                saga.ticketId(),
                Instant.parse("2025-01-01T00:00:01Z")
        );

        EventEnvelope<WalletDebitedData> envelope = new EventEnvelope<>(
                "event-1",
                "account.wallet.debited.v1",
                "v1",
                Instant.parse("2025-01-01T00:00:02Z"),
                "corr-1",
                "wallet-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        assertThat(applicationService.completeCalled).isTrue();
        assertThat(saga.ticketId()).isEqualTo(applicationService.lastSaga.ticketId());
    }

    @Test
    void completesSagaWhenWalletDebitAcknowledgedViaJsonOutbox() throws Exception {
        BetPlacementSaga saga = sampleSaga();
        sagaRepository.save(saga);

        WalletDebitedData payload = new WalletDebitedData(
                "wallet-1",
                "acct-1",
                "txn-1",
                BigDecimal.valueOf(12.5),
                BigDecimal.valueOf(87.5),
                "HKD",
                saga.ticketId(),
                Instant.parse("2025-01-01T00:00:01Z")
        );

        consumer.onMessage(walletDebitedOutboxPayload(payload, Instant.parse("2025-01-01T00:00:02Z"), "corr-1"));

        assertThat(applicationService.completeCalled).isTrue();
        assertThat(saga.ticketId()).isEqualTo(applicationService.lastSaga.ticketId());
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

    private byte[] walletDebitedOutboxPayload(WalletDebitedData payload, Instant occurredAt, String correlationId) throws Exception {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("eventId", "event-wallet-debited-1");
        root.put("eventType", "account.wallet.debited.v1");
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

        private boolean completeCalled;
        private BetPlacementSaga lastSaga;

        RecordingPlaceBetApplicationService(BetPlacementSagaRepository sagaRepository) {
            super(new NoopBetPlacementService(), new NoopTicketRepository(), sagaRepository, new NoopEventGateway(), Clock.systemUTC());
        }

        @Override
        public void completeBetAfterWalletDebit(BetPlacementSaga saga, com.zero.common.domain.events.wallet.WalletDebitedData walletDebited, Instant occurredAt) {
            this.completeCalled = true;
            this.lastSaga = saga;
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
