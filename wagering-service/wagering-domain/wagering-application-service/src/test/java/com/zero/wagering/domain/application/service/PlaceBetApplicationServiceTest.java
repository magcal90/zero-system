package com.zero.wagering.domain.application.service;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.wagering.domain.core.BetPlacementService;
import com.zero.wagering.domain.core.DefaultBetPlacementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class PlaceBetApplicationServiceTest {

    private static final Instant NOW = Instant.parse("2025-01-01T00:00:00Z");

    private RecordingTicketRepository ticketRepository;
    private RecordingEventGateway eventGateway;
    private PlaceBetApplicationService service;

    @BeforeEach
    void setUp() {
        ticketRepository = new RecordingTicketRepository();
        eventGateway = new RecordingEventGateway();
        BetPlacementService placementService = new DefaultBetPlacementService(Clock.fixed(NOW, ZoneOffset.UTC));
        service = new PlaceBetApplicationService(placementService, ticketRepository, eventGateway, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void publishesBetPlacedEvent() {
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
        PlaceBetCommand command = new PlaceBetCommand(
                null,
                UUID.randomUUID().toString(),
                null,
                "acct-1",
                "RETAIL_TERMINAL",
                "HKD",
                List.of(entry)
        );

        PlaceBetResult result = service.placeBet(command);
        assertNotNull(result.ticketId());
        assertEquals(1, result.acceptedBets().size());
        assertEquals(TicketStatus.ACCEPTED, result.status());
        assertEquals(1, result.acceptedCount());
        assertEquals(0, result.rejectedCount());

        WageringTicket storedTicket = ticketRepository.savedTicket;
        assertNotNull(storedTicket);
        assertEquals(result.ticketId(), storedTicket.ticketId());
        assertEquals(TicketStatus.ACCEPTED, storedTicket.status());
        assertEquals(1, storedTicket.acceptedCount());
        assertEquals(0, storedTicket.rejectedCount());

        EventEnvelope<BetPlacedData> envelope = eventGateway.publishedEvent;
        assertNotNull(envelope);
        assertEquals("betting.bet.placed.v1", envelope.eventType());
        assertEquals(result.ticketId(), envelope.payload().ticketId());
    }

    @Test
    void returnsStoredTicketForDuplicateRequest() {
        BetSelectionCommand selection = new BetSelectionCommand(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(0x1L),
                1,
                null
        );
        BetEntryCommand entry = new BetEntryCommand(
                null,
                "pool-dup",
                BigDecimal.ONE,
                BigDecimal.valueOf(5),
                1,
                BigDecimal.valueOf(5),
                selection
        );
        String requestId = UUID.randomUUID().toString();

        PlaceBetCommand command = new PlaceBetCommand(
                null,
                requestId,
                null,
                "acct-dup",
                "ONLINE_APP",
                "HKD",
                List.of(entry)
        );

        PlaceBetResult first = service.placeBet(command);
        PlaceBetResult second = service.placeBet(command);

        assertSame(first.ticketId(), second.ticketId());
        assertEquals(first.status(), second.status());
        assertEquals(first.acceptedCount(), second.acceptedCount());
        assertEquals(first.acceptedBets().size(), second.acceptedBets().size());
    }

    private static final class RecordingTicketRepository implements TicketRepository {

        private WageringTicket savedTicket;
        private final Map<String, WageringTicket> ticketsByRequest = new HashMap<>();

        @Override
        public void save(WageringTicket ticket) {
            this.savedTicket = ticket;
            if (ticket.requestId() != null) {
                ticketsByRequest.put(ticket.requestId(), ticket);
            }
        }

        @Override
        public java.util.Optional<WageringTicket> findByTicketId(String ticketId) {
            return java.util.Optional.empty();
        }

        @Override
        public java.util.Optional<WageringTicket> findByRequestId(String requestId) {
            return java.util.Optional.ofNullable(ticketsByRequest.get(requestId));
        }
    }

    private static final class RecordingEventGateway implements WageringEventGateway {

        private EventEnvelope<BetPlacedData> publishedEvent;

        @Override
        public void publishBetPlaced(EventEnvelope<BetPlacedData> envelope) {
            this.publishedEvent = envelope;
        }
    }
}
