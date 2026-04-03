package com.zero.wagering.domain.application.service;

import java.time.Instant;
import java.util.Optional;

/**
 * Persistence port for PlaceBet idempotency keys.
 */
public interface IdempotencyRecordRepository {

    /**
     * Attempts to reserve an idempotency key for the given account.
     *
     * @return {@code true} if the reservation succeeded, {@code false} if the key already exists.
     */
    boolean reserve(String requestId, String accountId, Instant expiresAt);

    Optional<IdempotencyRecord> find(String requestId, String accountId);

    void update(String requestId, String accountId, String ticketId, TicketStatus status, Instant updatedAt);
}
