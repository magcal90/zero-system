package com.zero.wagering.application.web;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.wagering.domain.application.service.BetPlacementSaga;
import com.zero.wagering.domain.application.service.BetPlacementSagaRepository;
import com.zero.wagering.domain.application.service.PlaceBetApplicationService;
import com.zero.wagering.domain.application.service.TicketRepository;
import com.zero.wagering.domain.application.service.WageringTicket;
import com.zero.wagering.domain.application.service.WageringEventGateway;
import com.zero.wagering.domain.core.DefaultBetPlacementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WageringRestControllerTest {

    private MockMvc mockMvc;
    private JsonMapper jsonMapper;
    private RecordingTicketRepository ticketRepository;
    private RecordingEventGateway eventGateway;
    private RecordingSagaRepository sagaRepository;
    private Clock clock;

    private PlaceBetRequestDto requestDto;

    @BeforeEach
    void setUp() {
        jsonMapper = JsonMapper.builder().findAndAddModules().build();
        clock = Clock.fixed(Instant.parse("2025-01-01T00:00:00Z"), ZoneOffset.UTC);
        ticketRepository = new RecordingTicketRepository();
        eventGateway = new RecordingEventGateway();
        sagaRepository = new RecordingSagaRepository();

        PlaceBetApplicationService placeBetApplicationService =
                new PlaceBetApplicationService(new DefaultBetPlacementService(clock), ticketRepository, sagaRepository, eventGateway, clock);
        WageringRestController controller = new WageringRestController(placeBetApplicationService);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setMessageConverters(new JacksonJsonHttpMessageConverter(jsonMapper))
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
                        .content(jsonMapper.writeValueAsBytes(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticketId").isNotEmpty())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.acceptedCount").value(0))
                .andExpect(jsonPath("$.acceptedBets").isEmpty());

        assertThat(ticketRepository.savedTicket).isNull();
        assertThat(eventGateway.betPlacedEvents.size()).isEqualTo(1);
        assertThat(eventGateway.poolRegistrationRequested).isNotNull();
        assertThat(eventGateway.walletDebitRequested).isNotNull();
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

        @Override
        public Optional<WageringTicket> findByCorrelationId(String correlationId) {
            return Optional.empty();
        }

        @Override
        public Optional<WageringTicket> findByBetId(String betId) {
            return Optional.empty();
        }

        @Override
        public List<WageringTicket> findByAccountId(String accountId, int page, int size) {
            return List.of();
        }

        @Override
        public long countByAccountId(String accountId) {
            return 0;
        }
    }

    private static final class RecordingSagaRepository implements BetPlacementSagaRepository {

        private BetPlacementSaga savedSaga;

        @Override
        public void save(BetPlacementSaga saga) {
            this.savedSaga = saga;
        }

        @Override
        public Optional<BetPlacementSaga> findByRequestId(String requestId) {
            return Optional.ofNullable(savedSaga);
        }

        @Override
        public Optional<BetPlacementSaga> findByTicketId(String ticketId) {
            return Optional.empty();
        }
    }

    private static final class RecordingEventGateway implements WageringEventGateway {

        private final List<com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.bets.BetPlacementRequestedData>> betRequestedEvents = new ArrayList<>();
        private final List<com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.bets.BetPlacedData>> betPlacedEvents = new ArrayList<>();
        private com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.bets.PoolRegistrationRequestedData> poolRegistrationRequested;
        private com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.wallet.WalletDebitRequestedData> walletDebitRequested;

        @Override
        public void publishBetRequested(com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.bets.BetPlacementRequestedData> envelope) {
            betRequestedEvents.add(envelope);
        }

        @Override
        public void publishBetPlaced(com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.bets.BetPlacedData> envelope) {
            betPlacedEvents.add(envelope);
        }

        @Override
        public void publishRollBetPlaced(com.zero.common.domain.events.EventEnvelope<java.util.Map<String, Object>> envelope) {
            // no-op for tests
        }

        @Override
        public void publishPoolRegistrationRequested(com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.bets.PoolRegistrationRequestedData> envelope) {
            poolRegistrationRequested = envelope;
        }

        @Override
        public void publishWalletDebitRequested(com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.wallet.WalletDebitRequestedData> envelope) {
            walletDebitRequested = envelope;
        }

        @Override
        public void publishWalletRefundRequested(com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.wallet.WalletRefundRequestedData> envelope) {
            // no-op for tests
        }

        @Override
        public void publishTicketIssued(com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.ticket.TicketIssuedData> envelope) {
            // no-op for tests
        }

        @Override
        public void publishTicketUpdated(com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.ticket.TicketUpdatedData> envelope) {
            // no-op for tests
        }
    }
}
