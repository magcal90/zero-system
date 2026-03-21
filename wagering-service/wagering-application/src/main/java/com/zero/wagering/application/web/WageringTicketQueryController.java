package com.zero.wagering.application.web;

import com.zero.wagering.domain.application.service.TicketRepository;
import com.zero.wagering.domain.application.service.WageringTicket;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/wagering")
class WageringTicketQueryController {

    private static final int MAX_PAGE_SIZE = 100;
    private final TicketRepository ticketRepository;

    WageringTicketQueryController(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    @GetMapping("/tickets/{ticketId}")
    ResponseEntity<TicketViewDto> getTicket(@PathVariable String ticketId) {
        return ticketRepository.findByTicketId(ticketId)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping(value = "/tickets", params = "requestId")
    ResponseEntity<TicketViewDto> getTicketByRequest(@RequestParam String requestId) {
        return ticketRepository.findByRequestId(requestId)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/accounts/{accountId}/tickets")
    ResponseEntity<WageringTicketHistoryResponse> getAccountTickets(@PathVariable String accountId,
                                                                    @RequestParam(name = "page", defaultValue = "0") int page,
                                                                    @RequestParam(name = "size", defaultValue = "20") int size,
                                                                    @RequestParam(name = "status", required = false) String status) {
        int normalizedPage = Math.max(0, page);
        int pageSize = Math.max(1, Math.min(MAX_PAGE_SIZE, size));
        long totalTickets = ticketRepository.countByAccountId(accountId);
        List<TicketViewDto> tickets = ticketRepository.findByAccountId(accountId, normalizedPage, pageSize).stream()
                .filter(ticket -> statusMatches(ticket, status))
                .map(this::toResponse)
                .toList();
        long start = (long) normalizedPage * pageSize;
        boolean hasNext = start + pageSize < totalTickets;
        return ResponseEntity.ok(new WageringTicketHistoryResponse(
                new WageringTicketHistoryResponse.PageMetadata(normalizedPage, pageSize, totalTickets, hasNext),
                tickets
        ));
    }

    @GetMapping("/accounts/{accountId}/bet-transactions")
    ResponseEntity<WageringBetTransactionHistoryResponse> getAccountBetTransactions(@PathVariable String accountId,
                                                                                     @RequestParam(name = "page", defaultValue = "0") int page,
                                                                                     @RequestParam(name = "size", defaultValue = "20") int size,
                                                                                     @RequestParam(name = "poolId", required = false) String poolId) {
        int normalizedPage = Math.max(0, page);
        int pageSize = Math.max(1, Math.min(MAX_PAGE_SIZE, size));
        List<WageringTicket> sourceTickets = ticketRepository.findByAccountId(accountId, normalizedPage, pageSize);
        List<WageringBetTransactionHistoryResponse.BetTransactionView> transactions = sourceTickets.stream()
                .flatMap(ticket -> ticket.acceptedBets().stream()
                        .filter(bet -> !StringUtils.hasText(poolId) || poolId.equals(bet.poolId()))
                        .map(bet -> new WageringBetTransactionHistoryResponse.BetTransactionView(
                                ticket.ticketId(),
                                ticket.requestId(),
                                ticket.correlationId(),
                                ticket.accountId(),
                                ticket.createdAt(),
                                bet.betId(),
                                bet.poolId(),
                                bet.status().name(),
                                bet.totalStake()
                        )))
                .toList();
        long totalTickets = ticketRepository.countByAccountId(accountId);
        long start = (long) normalizedPage * pageSize;
        boolean hasNext = start + pageSize < totalTickets;
        return ResponseEntity.ok(new WageringBetTransactionHistoryResponse(
                new WageringBetTransactionHistoryResponse.PageMetadata(normalizedPage, pageSize, totalTickets, hasNext),
                transactions
        ));
    }

    @GetMapping("/tickets/trace")
    ResponseEntity<TicketViewDto> traceTicket(@RequestParam(name = "requestId", required = false) String requestId,
                                              @RequestParam(name = "ticketId", required = false) String ticketId,
                                              @RequestParam(name = "betId", required = false) String betId,
                                              @RequestParam(name = "correlationId", required = false) String correlationId) {
        int criteriaCount = countProvided(requestId, ticketId, betId, correlationId);
        if (criteriaCount != 1) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
        if (StringUtils.hasText(ticketId)) {
            return ticketRepository.findByTicketId(ticketId).map(this::toResponse).map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        }
        if (StringUtils.hasText(requestId)) {
            return ticketRepository.findByRequestId(requestId).map(this::toResponse).map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        }
        if (StringUtils.hasText(betId)) {
            return ticketRepository.findByBetId(betId).map(this::toResponse).map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        }
        return ticketRepository.findByCorrelationId(correlationId).map(this::toResponse).map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    private TicketViewDto toResponse(WageringTicket ticket) {
        return TicketViewMapper.toView(ticket);
    }

    private boolean statusMatches(WageringTicket ticket, String status) {
        if (!StringUtils.hasText(status)) {
            return true;
        }
        return ticket.status().name().equalsIgnoreCase(status.trim());
    }

    private int countProvided(String requestId, String ticketId, String betId, String correlationId) {
        int count = 0;
        if (StringUtils.hasText(requestId)) {
            count++;
        }
        if (StringUtils.hasText(ticketId)) {
            count++;
        }
        if (StringUtils.hasText(betId)) {
            count++;
        }
        if (StringUtils.hasText(correlationId)) {
            count++;
        }
        return count;
    }
}
