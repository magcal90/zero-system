package com.zero.wagering.application.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.Bet;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.BetStatus;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.wagering.domain.application.service.PlaceBetApplicationService;
import com.zero.wagering.domain.application.service.TicketRepository;
import com.zero.wagering.domain.application.service.WageringEventGateway;
import com.zero.wagering.domain.application.service.WageringTicket;
import com.zero.wagering.domain.core.DefaultBetPlacementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WageringRestControllerTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;
    private RecordingTicketRepository ticketRepository;
    private RecordingEventGateway eventGateway;
    private Clock clock;

    private PlaceBetRequestDto requestDto;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().findAndRegisterModules();
        clock = Clock.fixed(Instant.parse("2025-01-01T00:00:00Z"), ZoneOffset.UTC);
        ticketRepository = new RecordingTicketRepository();
        eventGateway = new RecordingEventGateway();

        PlaceBetApplicationService placeBetApplicationService =
                new PlaceBetApplicationService(new DefaultBetPlacementService(clock), ticketRepository, eventGateway, clock);
        WageringRestController controller = new WageringRestController(placeBetApplicationService);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();

        BetSelectionDto selectionDto = new BetSelectionDto(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(0x1L),
                1,
                Map.of()
        );
        BetEntryDto entryDto = new BetEntryDto(
                null,
                "pool-1",
                BigDecimal.ONE,
                BigDecimal.valueOf(5),
                1,
                BigDecimal.valueOf(5),
                selectionDto
        );
        requestDto = new PlaceBetRequestDto(
                null,
                "req-1",
                null,
                "acct-1",
                "RETAIL_TERMINAL",
                "HKD",
                List.of(entryDto)
        );
    }

    @Test
    void placeBetReturnsCreatedWithTicket() throws Exception {
        mockMvc.perform(post("/api/v1/wagering/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticketId").isNotEmpty())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.acceptedCount").value(1))
                .andExpect(jsonPath("$.rejectedCount").value(0))
                .andExpect(jsonPath("$.acceptedBets[0].betId").isNotEmpty());

        WageringTicket storedTicket = ticketRepository.savedTicket;
        UUID.fromString(storedTicket.ticketId());
        Bet persistedBet = storedTicket.acceptedBets().get(0);
        BetSelection selection = persistedBet.selections().get(0);

        org.junit.jupiter.api.Assertions.assertEquals(List.of(0x1L), selection.placeMasks());
        org.junit.jupiter.api.Assertions.assertEquals("acct-1", persistedBet.accountId());
        org.junit.jupiter.api.Assertions.assertEquals("RETAIL_TERMINAL", storedTicket.channel());
        org.junit.jupiter.api.Assertions.assertEquals(1, eventGateway.publishedEvents.size());
    }

    private static final class RecordingTicketRepository implements TicketRepository {

        private WageringTicket savedTicket;

        @Override
        public void save(WageringTicket ticket) {
            this.savedTicket = ticket;
        }

        @Override
        public Optional<WageringTicket> findByTicketId(String ticketId) {
            return Optional.empty();
        }

        @Override
        public Optional<WageringTicket> findByRequestId(String requestId) {
            return Optional.ofNullable(savedTicket);
        }
    }

    private static final class RecordingEventGateway implements WageringEventGateway {

        private final List<com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.bets.BetPlacedData>> publishedEvents = new java.util.ArrayList<>();

        @Override
        public void publishBetPlaced(com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.bets.BetPlacedData> envelope) {
            publishedEvents.add(envelope);
        }
    }
}
