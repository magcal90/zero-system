package com.zero.wagering.domain.application.service;

import java.util.Optional;

/**
 * Persistence port for storing wagering tickets.
 */
public interface TicketRepository {

    void save(WageringTicket ticket);

    Optional<WageringTicket> findByTicketId(String ticketId);

    Optional<WageringTicket> findByRequestId(String requestId);
}
