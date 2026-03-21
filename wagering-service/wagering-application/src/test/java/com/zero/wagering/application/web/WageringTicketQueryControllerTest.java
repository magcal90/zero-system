package com.zero.wagering.application.web;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.Bet;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.BetStatus;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.wagering.domain.application.service.TicketRepository;
import com.zero.wagering.domain.application.service.TicketStatus;
import com.zero.wagering.domain.application.service.WageringTicket;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WageringTicketQueryControllerTest {

    private MockMvc mockMvc;
    private InMemoryTicketRepository ticketRepository;

    @BeforeEach
    void setUp() {
        ticketRepository = new InMemoryTicketRepository();
        WageringTicketQueryController controller = new WageringTicketQueryController(ticketRepository);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void getAccountTicketsReturnsPagedHistory() throws Exception {
        ticketRepository.save(sampleTicket("ticket-1", "req-1", "bet-1", Instant.parse("2025-01-01T00:00:00Z")));
        ticketRepository.save(sampleTicket("ticket-2", "req-2", "bet-2", Instant.parse("2025-01-02T00:00:00Z")));

        mockMvc.perform(get("/api/v1/wagering/accounts/{accountId}/tickets", "acct-1")
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalTickets").value(2))
                .andExpect(jsonPath("$.tickets.length()").value(1));
    }

    @Test
    void getAccountBetTransactionsReturnsFlattenedTransactions() throws Exception {
        ticketRepository.save(sampleTicket("ticket-1", "req-1", "bet-1", Instant.parse("2025-01-01T00:00:00Z")));

        mockMvc.perform(get("/api/v1/wagering/accounts/{accountId}/bet-transactions", "acct-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactions.length()").value(1))
                .andExpect(jsonPath("$.transactions[0].betId").value("bet-1"));
    }

    @Test
    void traceByBetIdReturnsTicket() throws Exception {
        ticketRepository.save(sampleTicket("ticket-1", "req-1", "bet-1", Instant.parse("2025-01-01T00:00:00Z")));

        mockMvc.perform(get("/api/v1/wagering/tickets/trace")
                        .param("betId", "bet-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketId").value("ticket-1"));
    }

    private WageringTicket sampleTicket(String ticketId, String requestId, String betId, Instant createdAt) {
        BetSelection selection = new BetSelection(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(1L),
                1,
                java.util.Map.of()
        );
        Bet bet = new Bet(
                betId,
                "acct-1",
                "WIN",
                List.of(selection),
                BigDecimal.ONE,
                BigDecimal.TEN,
                1,
                BigDecimal.TEN,
                BetStatus.ACCEPTED,
                createdAt
        );
        return new WageringTicket(
                ticketId,
                requestId,
                "corr-" + ticketId,
                "acct-1",
                "ONLINE",
                "HKD",
                createdAt,
                TicketStatus.ACCEPTED,
                1,
                0,
                List.of(bet)
        );
    }

    private static final class InMemoryTicketRepository implements TicketRepository {

        private final List<WageringTicket> tickets = new ArrayList<>();

        @Override
        public void save(WageringTicket ticket) {
            tickets.add(ticket);
        }

        @Override
        public Optional<WageringTicket> findByTicketId(String ticketId) {
            return tickets.stream().filter(ticket -> ticket.ticketId().equals(ticketId)).findFirst();
        }

        @Override
        public Optional<WageringTicket> findByRequestId(String requestId) {
            return tickets.stream().filter(ticket -> ticket.requestId().equals(requestId)).findFirst();
        }

        @Override
        public Optional<WageringTicket> findByCorrelationId(String correlationId) {
            return tickets.stream().filter(ticket -> ticket.correlationId().equals(correlationId)).findFirst();
        }

        @Override
        public Optional<WageringTicket> findByBetId(String betId) {
            return tickets.stream()
                    .filter(ticket -> ticket.acceptedBets().stream().anyMatch(bet -> bet.betId().equals(betId)))
                    .findFirst();
        }

        @Override
        public List<WageringTicket> findByAccountId(String accountId, int page, int size) {
            List<WageringTicket> filtered = tickets.stream()
                    .filter(ticket -> ticket.accountId().equals(accountId))
                    .sorted(Comparator.comparing(WageringTicket::createdAt).reversed())
                    .toList();
            int normalizedPage = Math.max(0, page);
            int pageSize = Math.max(1, size);
            int from = Math.min(normalizedPage * pageSize, filtered.size());
            int to = Math.min(from + pageSize, filtered.size());
            return filtered.subList(from, to);
        }

        @Override
        public long countByAccountId(String accountId) {
            return tickets.stream().filter(ticket -> ticket.accountId().equals(accountId)).count();
        }
    }
}
