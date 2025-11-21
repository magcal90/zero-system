package com.zero.wagering.domain.application.service;

import java.time.Instant;

/**
 * Snapshot stored to guarantee idempotent PlaceBet handling.
 */
public record IdempotencyRecord(
        String requestId,
        String accountId,
        String ticketId,
        TicketStatus status,
        Instant updatedAt) {
}
