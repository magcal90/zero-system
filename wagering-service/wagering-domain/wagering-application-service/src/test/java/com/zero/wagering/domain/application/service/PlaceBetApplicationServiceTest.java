package com.zero.wagering.domain.application.service;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetPlacementRequestedData;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.bets.BetRejectedReason;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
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
    void completeBetAfterWalletDebitPersistsTicketAndPublishesPlacedEvents() {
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

        assertTrue(ticketRepository.ticketsById.containsKey(pending.ticketId()));
        assertEquals(TicketStatus.ACCEPTED, ticketRepository.ticketsById.get(pending.ticketId()).status());
        assertEquals(1, eventGateway.betPlacedEvents.size());

        BetPlacementSaga updated = sagaRepository.sagasByRequest.get(command.requestId());
        assertEquals(BetPlacementSagaStatus.COMPLETED, updated.status());
    }

    @Test
    void handleBetRejectedRequestsRefundAndMarksTicketRejected() {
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

        service.handleBetRejected(betRejected, NOW.plusSeconds(3));

        assertEquals(1, eventGateway.walletRefundRequestedEvents.size());
        assertEquals(TicketStatus.REJECTED, ticketRepository.ticketsById.get(pending.ticketId()).status());
        BetPlacementSaga updated = sagaRepository.sagasByRequest.get(command.requestId());
        assertEquals(BetPlacementSagaStatus.DEBIT_FAILED, updated.status());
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
        private EventEnvelope<WalletDebitRequestedData> walletDebitRequested;
        private final List<EventEnvelope<WalletRefundRequestedData>> walletRefundRequestedEvents = new ArrayList<>();

        @Override
        public void publishBetRequested(EventEnvelope<BetPlacementRequestedData> envelope) {
            betRequestedEvents.add(envelope);
        }

        @Override
        public void publishBetPlaced(EventEnvelope<BetPlacedData> envelope) {
            betPlacedEvents.add(envelope);
        }

        @Override
        public void publishWalletDebitRequested(EventEnvelope<WalletDebitRequestedData> envelope) {
            walletDebitRequested = envelope;
        }

        @Override
        public void publishWalletRefundRequested(EventEnvelope<WalletRefundRequestedData> envelope) {
            walletRefundRequestedEvents.add(envelope);
        }
    }
}
