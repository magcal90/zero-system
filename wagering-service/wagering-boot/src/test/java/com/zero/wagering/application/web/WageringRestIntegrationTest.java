package com.zero.wagering.application.web;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.zero.common.dataaccess.outbox.OutboxEventRepository;
import com.zero.wagering.boot.WageringBootApplication;
import com.zero.wagering.domain.application.service.PoolAvailabilitySnapshotRepository;
import com.zero.wagering.domain.application.service.PoolAvailabilityService;
import com.zero.wagering.domain.application.service.PoolAvailabilityStatus;
import com.zero.wagering.domain.application.service.BetPlacementSaga;
import com.zero.wagering.domain.application.service.BetPlacementSagaRepository;
import com.zero.wagering.domain.application.service.BetPlacementSagaStatus;
import com.zero.wagering.domain.application.service.TicketRepository;
import com.zero.wagering.domain.application.service.TicketStatus;
import com.zero.wagering.domain.application.service.WageringTicket;
import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.Bet;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.bets.BetStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        classes = WageringBootApplication.class,
        properties = {
                "spring.kafka.listener.auto-startup=false",
                "spring.main.allow-bean-definition-overriding=true"
        }
)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles({"test", "wagering-rest-test"})
@Import(WageringRestIntegrationTest.IntegrationOverrides.class)
@Transactional
class WageringRestIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private BetPlacementSagaRepository sagaRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PoolAvailabilitySnapshotRepository poolAvailabilitySnapshotRepository;

    @BeforeEach
    void setUp() {
        outboxEventRepository.deleteAll();
    }

    @Test
    void placeBetCreatesPendingSagaAndEmitsEvents() throws Exception {
        String payload = """
                {
                  "ticketId": "ticket-rest-1",
                  "requestId": "req-rest-1",
                  "correlationId": "corr-rest-1",
                  "accountId": "acct-rest-1",
                  "channel": "ONLINE_APP",
                  "currency": "HKD",
                  "bets": [
	                    {
	                      "betId": "bet-rest-1",
	                      "poolId": "WIN",
	                      "betUnit": 1,
	                      "selection": {
	                        "poolType": "WIN",
	                        "selectionFormat": "SIMPLE",
                        "placeMasks": [1],
                        "metadata": {
                          "runner": "1"
                        }
                      }
                    }
                  ]
                }
                """;

        String responseBody = mockMvc.perform(post("/api/v1/wagering/tickets")
                        .contentType("application/json")
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticketId").value("ticket-rest-1"))
                .andExpect(jsonPath("$.correlationId").value("corr-rest-1"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.acceptedCount").value(0))
                .andExpect(jsonPath("$.rejectedCount").value(0))
                .andExpect(jsonPath("$.acceptedBets").isEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode response = objectMapper.readTree(responseBody);
        assertThat(response.path("acceptedBets").size()).isZero();

        assertThat(ticketRepository.findByTicketId("ticket-rest-1")).isEmpty();

        Optional<BetPlacementSaga> maybeSaga = sagaRepository.findByRequestId("req-rest-1");
        assertThat(maybeSaga).isPresent();
        BetPlacementSaga saga = maybeSaga.orElseThrow();
        assertThat(saga.status()).isEqualTo(BetPlacementSagaStatus.POOL_REQUESTED);
        assertThat(saga.betDescriptors()).hasSize(1);
        assertThat(saga.totalStake()).isEqualByComparingTo(BigDecimal.valueOf(5));

        assertThat(outboxEventRepository.findAll())
                .extracting(message -> message.getTopic())
                .contains("zero.wagering.evt.v1", "zero.wallet.cmd.v1");
    }

    @Test
    void placeBetIgnoresCallerSuppliedDerivedStakeFields() throws Exception {
        String payload = """
                {
                  "ticketId": "ticket-derived-1",
                  "requestId": "req-derived-1",
                  "correlationId": "corr-derived-1",
                  "accountId": "acct-derived-1",
                  "channel": "ONLINE_APP",
                  "currency": "HKD",
                  "bets": [
                    {
                      "betId": "bet-derived-1",
                      "poolId": "WIN",
                      "betUnit": 1,
                      "baseStake": 10,
                      "combinationsCount": 1,
                      "totalStake": 9,
                      "selection": {
                        "poolType": "WIN",
                        "selectionFormat": "SIMPLE",
                        "placeMasks": [7]
                      }
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/api/v1/wagering/tickets")
                        .contentType("application/json")
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticketId").value("ticket-derived-1"))
                .andExpect(jsonPath("$.status").value("PENDING"));

        Optional<BetPlacementSaga> maybeSaga = sagaRepository.findByRequestId("req-derived-1");
        assertThat(maybeSaga).isPresent();
        BetPlacementSaga saga = maybeSaga.orElseThrow();
        assertThat(saga.totalStake()).isEqualByComparingTo(BigDecimal.valueOf(15));
        assertThat(saga.betDescriptors().getFirst().baseStake()).isEqualByComparingTo(BigDecimal.valueOf(5));
        assertThat(saga.betDescriptors().getFirst().combinationsCount()).isEqualTo(3);
        assertThat(saga.betDescriptors().getFirst().selection().lineCount()).isNull();
    }

    @Test
    void placeBetReturnsBadRequestWhenSelectionPoolTypeMissing() throws Exception {
        String payload = """
                {
                  "ticketId": "ticket-invalid-2",
                  "requestId": "req-invalid-2",
                  "correlationId": "corr-invalid-2",
                  "accountId": "acct-invalid-2",
                  "channel": "ONLINE_APP",
                  "currency": "HKD",
                  "bets": [
	                    {
	                      "betId": "bet-invalid-2",
	                      "poolId": "WIN",
	                      "betUnit": 1,
	                      "selection": {
	                        "selectionFormat": "SIMPLE",
	                        "placeMasks": [1]
                      }
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/api/v1/wagering/tickets")
                        .contentType("application/json")
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.timestamp").exists());

        assertThat(outboxEventRepository.findAll()).isEmpty();
        assertThat(sagaRepository.findByRequestId("req-invalid-2")).isEmpty();
    }

    @Test
    void getTicketReturnsStoredTicket() throws Exception {
        WageringTicket ticket = sampleTicket("ticket-view", "request-view");
        ticketRepository.save(ticket);

        mockMvc.perform(get("/api/v1/wagering/tickets/{ticketId}", "ticket-view"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketId").value("ticket-view"))
                .andExpect(jsonPath("$.acceptedCount").value(1));
    }

    @Test
    void getTicketByRequestIdReturnsStoredTicket() throws Exception {
        WageringTicket ticket = sampleTicket("ticket-req", "request-lookup");
        ticketRepository.save(ticket);

        mockMvc.perform(get("/api/v1/wagering/tickets")
                        .param("requestId", "request-lookup"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketId").value("ticket-req"));
    }

    @Test
    void getAccountTicketHistoryReturnsPagedItems() throws Exception {
        ticketRepository.save(sampleTicket("ticket-acct-1", "request-acct-1"));
        ticketRepository.save(sampleTicket("ticket-acct-2", "request-acct-2"));

        mockMvc.perform(get("/api/v1/wagering/accounts/{accountId}/tickets", "acct-rest-1")
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.page").value(0))
                .andExpect(jsonPath("$.page.size").value(1))
                .andExpect(jsonPath("$.page.totalTickets").value(2))
                .andExpect(jsonPath("$.tickets.length()").value(1));
    }

    @Test
    void getAccountBetTransactionsReturnsFlattenedBets() throws Exception {
        ticketRepository.save(sampleTicket("ticket-btx-1", "request-btx-1"));

        mockMvc.perform(get("/api/v1/wagering/accounts/{accountId}/bet-transactions", "acct-rest-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactions.length()").value(1))
                .andExpect(jsonPath("$.transactions[0].ticketId").value("ticket-btx-1"))
                .andExpect(jsonPath("$.transactions[0].betId").value("bet-view"));
    }

    @Test
    void traceTicketByBetIdReturnsTicket() throws Exception {
        ticketRepository.save(sampleTicket("ticket-trace-1", "request-trace-1"));

        mockMvc.perform(get("/api/v1/wagering/tickets/trace")
                        .param("betId", "bet-view"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketId").value("ticket-trace-1"));
    }

    @Test
    void traceTicketRejectsInvalidCriteria() throws Exception {
        mockMvc.perform(get("/api/v1/wagering/tickets/trace")
                        .param("ticketId", "ticket-1")
                        .param("requestId", "req-1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getPoolAvailabilityReturnsSnapshot() throws Exception {
        poolAvailabilitySnapshotRepository.save(PoolAvailabilityStatus.open(
                "pool-rest-1",
                "race-rest-1",
                Instant.parse("2025-01-01T00:10:00Z")
        ));

        mockMvc.perform(get("/api/v1/wagering/pools/{poolId}/availability", "pool-rest-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.poolId").value("pool-rest-1"))
                .andExpect(jsonPath("$.raceId").value("race-rest-1"))
                .andExpect(jsonPath("$.accepting").value(true));
    }

    @Test
    void listPoolAvailabilityReturnsAllSnapshots() throws Exception {
        poolAvailabilitySnapshotRepository.saveAll(List.of(
                PoolAvailabilityStatus.open("pool-rest-1", "race-rest-1", Instant.parse("2025-01-01T00:10:00Z")),
                PoolAvailabilityStatus.closed("pool-rest-2", "race-rest-2", Instant.parse("2025-01-01T00:15:00Z"))
        ));

        mockMvc.perform(get("/api/v1/wagering/pools/availability"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].poolId").isNotEmpty())
                .andExpect(jsonPath("$[1].accepting").value(false));
    }

    private WageringTicket sampleTicket(String ticketId, String requestId) {
        BetSelection selection = new BetSelection(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(1L),
                1,
                java.util.Map.of()
        );
        Bet bet = new Bet(
                "bet-view",
                "acct-rest-1",
                "WIN",
                List.of(selection),
                BigDecimal.ONE,
                BigDecimal.TEN,
                1,
                BigDecimal.TEN,
                BetStatus.ACCEPTED,
                Instant.parse("2025-01-01T00:00:00Z")
        );
        return new WageringTicket(
                ticketId,
                requestId,
                "corr-rest",
                "acct-rest-1",
                "ONLINE_APP",
                "HKD",
                Instant.parse("2025-01-01T00:00:00Z"),
                TicketStatus.ACCEPTED,
                1,
                0,
                List.of(bet)
        );
    }

    @TestConfiguration(proxyBeanMethods = false)
    @Profile("wagering-rest-test")
    static class IntegrationOverrides {
        @Bean
        PoolAvailabilityService poolAvailabilityService() {
            return PoolAvailabilityService.alwaysOpen();
        }
    }
}
