package com.zero.wagering.domain.application.service;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetPlacementRequestedData;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;
import com.zero.common.domain.events.bets.BetRejectedReason;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.common.domain.events.ticket.TicketIssuedData;
import com.zero.common.domain.events.ticket.TicketUpdatedData;
import com.zero.wagering.domain.core.BetPlacementService;
import com.zero.wagering.domain.core.DefaultBetPlacementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaceBetApplicationServiceTest {

    private static final Instant NOW = Instant.parse("2025-01-01T00:00:00Z");

    private RecordingTicketRepository ticketRepository;
    private RecordingSagaRepository sagaRepository;
    private RecordingEventGateway eventGateway;
    private PlaceBetApplicationService service;

    @BeforeEach
    void setUp() {
        ticketRepository = new RecordingTicketRepository();
        sagaRepository = new RecordingSagaRepository();
        eventGateway = new RecordingEventGateway();
        BetPlacementService placementService = new DefaultBetPlacementService(Clock.fixed(NOW, ZoneOffset.UTC));
        service = new PlaceBetApplicationService(
                placementService,
                ticketRepository,
                sagaRepository,
                eventGateway,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void placeBetCreatesPendingSagaAndPublishesEvents() {
        PlaceBetCommand command = sampleCommand();

        PlaceBetResult result = service.placeBet(command);

        assertEquals(TicketStatus.PENDING, result.status());
        assertEquals(0, result.acceptedCount());
        assertTrue(result.acceptedBets().isEmpty());

        assertEquals(1, eventGateway.betRequestedEvents.size());
        assertNotNull(eventGateway.walletDebitRequested);
        assertTrue(eventGateway.poolRegisterRequestedEvents.isEmpty());
        assertTrue(eventGateway.betPlacedEvents.isEmpty());

        BetPlacementSaga savedSaga = sagaRepository.sagasByRequest.get(command.requestId());
        assertNotNull(savedSaga);
        assertEquals(BetPlacementSagaStatus.DEBIT_REQUESTED, savedSaga.status());
        assertEquals(result.ticketId(), savedSaga.ticketId());
        assertEquals(1, savedSaga.betDescriptors().size());
    }

    @Test
    void duplicateRequestReturnsSameTicketAndPendingStatus() {
        PlaceBetCommand command = sampleCommand();

        PlaceBetResult first = service.placeBet(command);
        PlaceBetResult second = service.placeBet(command);

        assertEquals(first.ticketId(), second.ticketId());
        assertEquals(TicketStatus.PENDING, second.status());
        assertEquals(1, eventGateway.betRequestedEvents.size());
    }

    @Test
    void completeBetAfterWalletDebitPublishesPoolRegistrationAndMarksSagaAwaitingPool() {
        PlaceBetCommand command = sampleCommand();
        PlaceBetResult pending = service.placeBet(command);

        BetPlacementSaga saga = sagaRepository.sagasByRequest.get(command.requestId());
        WalletDebitedData walletDebited = new WalletDebitedData(
                "wallet-test",
                "acct-1",
                "txn-1",
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(95),
                "HKD",
                pending.ticketId(),
                NOW.plusSeconds(1)
        );
        service.completeBetAfterWalletDebit(saga, walletDebited, NOW.plusSeconds(5));

        assertEquals(1, eventGateway.poolRegisterRequestedEvents.size());
        assertEquals(1, eventGateway.betPlacedEvents.size());

        BetPlacementSaga updated = sagaRepository.sagasByRequest.get(command.requestId());
        assertEquals(BetPlacementSagaStatus.POOL_REQUESTED, updated.status());
        assertTrue(ticketRepository.ticketsById.isEmpty());
    }

    @Test
    void handlePoolRegisterAcceptedFinalisesTicketAndPublishesUpdate() {
        PlaceBetCommand command = sampleCommand();
        PlaceBetResult pending = service.placeBet(command);
        BetPlacementSaga saga = sagaRepository.sagasByRequest.get(command.requestId());

        WalletDebitedData walletDebited = new WalletDebitedData(
                "wallet-test",
                "acct-1",
                "txn-1",
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(95),
                "HKD",
                pending.ticketId(),
                NOW.plusSeconds(1)
        );
        service.completeBetAfterWalletDebit(saga, walletDebited, NOW.plusSeconds(2));

        BetRegisteredData betRegistered = new BetRegisteredData(
                saga.betDescriptors().get(0).betId(),
                saga.ticketId(),
                saga.betDescriptors().get(0).poolId(),
                saga.accountId(),
                BigDecimal.valueOf(5),
                1,
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(5),
                saga.currency(),
                NOW.plusSeconds(3)
        );

        service.handlePoolRegisterAccepted(betRegistered, NOW.plusSeconds(4));

        WageringTicket ticket = ticketRepository.ticketsById.get(pending.ticketId());
        assertNotNull(ticket);
        assertEquals(TicketStatus.ACCEPTED, ticket.status());
        assertEquals(1, ticket.acceptedCount());
        assertEquals(1, eventGateway.ticketUpdatedEvents.size());
        assertEquals(1, eventGateway.ticketIssuedEvents.size());
        TicketUpdatedData payload = eventGateway.ticketUpdatedEvents.get(0).payload();
        assertEquals(ticket.ticketId(), payload.ticketId());
        assertEquals("ACCEPTED", payload.status());

        BetPlacementSaga completed = sagaRepository.sagasByRequest.get(command.requestId());
        assertEquals(BetPlacementSagaStatus.COMPLETED, completed.status());
    }

    @Test
    void handlePoolRegisterRejectedRequestsRefundAndMarksTicketRejected() {
        PlaceBetCommand command = sampleCommand();
        PlaceBetResult pending = service.placeBet(command);

        BetPlacementSaga saga = sagaRepository.sagasByRequest.get(command.requestId());
        BetRejectedData betRejected = new BetRejectedData(
                saga.betDescriptors().get(0).betId(),
                saga.ticketId(),
                saga.accountId(),
                saga.betDescriptors().get(0).poolId(),
                BetRejectedReason.POOL_CLOSED,
                "Pool locked",
                NOW.plusSeconds(3)
        );

        service.handlePoolRegisterRejected(betRejected, NOW.plusSeconds(3));

        assertEquals(1, eventGateway.walletRefundRequestedEvents.size());
        assertEquals(TicketStatus.REJECTED, ticketRepository.ticketsById.get(pending.ticketId()).status());
        BetPlacementSaga updated = sagaRepository.sagasByRequest.get(command.requestId());
        assertEquals(BetPlacementSagaStatus.DEBIT_FAILED, updated.status());
    }

    @Test
    void finalizeAfterWalletRefundUpdatesTicketAndPublishesEvent() {
        PlaceBetCommand command = sampleCommand();
        PlaceBetResult pending = service.placeBet(command);

        BetPlacementSaga saga = sagaRepository.sagasByRequest.get(command.requestId());
        BetRejectedData betRejected = new BetRejectedData(
                saga.betDescriptors().get(0).betId(),
                saga.ticketId(),
                saga.accountId(),
                saga.betDescriptors().get(0).poolId(),
                BetRejectedReason.POOL_CLOSED,
                "Pool locked",
                NOW.plusSeconds(3)
        );
        service.handlePoolRegisterRejected(betRejected, NOW.plusSeconds(3));

        BetPlacementSaga failedSaga = sagaRepository.sagasByRequest.get(command.requestId());
        WalletRefundedData walletRefunded = new WalletRefundedData(
                "wallet-test",
                saga.accountId(),
                "txn-2",
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(95),
                "HKD",
                saga.ticketId(),
                "POOL_CLOSED",
                NOW.plusSeconds(6)
        );

        service.finalizeAfterWalletRefund(failedSaga, walletRefunded, NOW.plusSeconds(10));

        WageringTicket updatedTicket = ticketRepository.ticketsById.get(pending.ticketId());
        assertEquals(TicketStatus.REJECTED, updatedTicket.status());
        assertEquals(1, eventGateway.ticketUpdatedEvents.size());
        TicketUpdatedData payload = eventGateway.ticketUpdatedEvents.get(0).payload();
        assertEquals(saga.ticketId(), payload.ticketId());
        assertEquals("REJECTED", payload.status());
        assertEquals(BigDecimal.valueOf(5), payload.refundAmount());
        assertEquals("HKD", payload.currency());
    }

    private PlaceBetCommand sampleCommand() {
        BetSelectionCommand selection = new BetSelectionCommand(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(0x1L),
                1,
                null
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
                UUID.randomUUID().toString(),
                null,
                "acct-1",
                "RETAIL_TERMINAL",
                "HKD",
                List.of(entry)
        );
    }

    private static final class RecordingTicketRepository implements TicketRepository {

        private final Map<String, WageringTicket> ticketsByRequest = new HashMap<>();
        private final Map<String, WageringTicket> ticketsById = new HashMap<>();

        @Override
        public void save(WageringTicket ticket) {
            if (ticket.requestId() != null) {
                ticketsByRequest.put(ticket.requestId(), ticket);
            }
            ticketsById.put(ticket.ticketId(), ticket);
        }

        @Override
        public Optional<WageringTicket> findByTicketId(String ticketId) {
            return Optional.ofNullable(ticketsById.get(ticketId));
        }

        @Override
        public Optional<WageringTicket> findByRequestId(String requestId) {
            return Optional.ofNullable(ticketsByRequest.get(requestId));
        }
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

    private static final class RecordingEventGateway implements WageringEventGateway {

        private final List<EventEnvelope<BetPlacementRequestedData>> betRequestedEvents = new ArrayList<>();
        private final List<EventEnvelope<BetPlacedData>> betPlacedEvents = new ArrayList<>();
        private final List<EventEnvelope<PoolRegistrationRequestedData>> poolRegisterRequestedEvents = new ArrayList<>();
        private EventEnvelope<WalletDebitRequestedData> walletDebitRequested;
        private final List<EventEnvelope<WalletRefundRequestedData>> walletRefundRequestedEvents = new ArrayList<>();
        private final List<EventEnvelope<TicketIssuedData>> ticketIssuedEvents = new ArrayList<>();
        private final List<EventEnvelope<TicketUpdatedData>> ticketUpdatedEvents = new ArrayList<>();

        @Override
        public void publishBetRequested(EventEnvelope<BetPlacementRequestedData> envelope) {
            betRequestedEvents.add(envelope);
        }

        @Override
        public void publishBetPlaced(EventEnvelope<BetPlacedData> envelope) {
            betPlacedEvents.add(envelope);
        }

        @Override
        public void publishPoolRegistrationRequested(EventEnvelope<PoolRegistrationRequestedData> envelope) {
            poolRegisterRequestedEvents.add(envelope);
        }

        @Override
        public void publishWalletDebitRequested(EventEnvelope<WalletDebitRequestedData> envelope) {
            walletDebitRequested = envelope;
        }

        @Override
        public void publishWalletRefundRequested(EventEnvelope<WalletRefundRequestedData> envelope) {
            walletRefundRequestedEvents.add(envelope);
        }

        @Override
        public void publishTicketIssued(EventEnvelope<TicketIssuedData> envelope) {
            ticketIssuedEvents.add(envelope);
        }

        @Override
        public void publishTicketUpdated(EventEnvelope<TicketUpdatedData> envelope) {
            ticketUpdatedEvents.add(envelope);
        }
    }
}
