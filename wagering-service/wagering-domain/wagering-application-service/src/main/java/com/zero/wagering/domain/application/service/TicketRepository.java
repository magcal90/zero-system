package com.zero.wagering.domain.application.service;

import java.util.Optional;
import java.util.List;

/**
 * Persistence port for storing wagering tickets.
 */
public interface TicketRepository {

    void save(WageringTicket ticket);

    Optional<WageringTicket> findByTicketId(String ticketId);

    Optional<WageringTicket> findByRequestId(String requestId);

    Optional<WageringTicket> findByCorrelationId(String correlationId);

    Optional<WageringTicket> findByBetId(String betId);

    List<WageringTicket> findByAccountId(String accountId, int page, int size);

    long countByAccountId(String accountId);
}
