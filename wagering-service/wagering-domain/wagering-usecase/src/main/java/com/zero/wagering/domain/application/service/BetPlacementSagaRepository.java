package com.zero.wagering.domain.application.service;

import java.util.Optional;
import java.time.Instant;
import java.util.List;

/**
 * Persistence boundary for bet placement saga snapshots.
 */
public interface BetPlacementSagaRepository {

    void save(BetPlacementSaga saga);

    Optional<BetPlacementSaga> findByRequestId(String requestId);

    Optional<BetPlacementSaga> findByTicketId(String ticketId);

    default List<BetPlacementSaga> findStalePoolRequested(Instant cutoffInclusive, int limit) {
        return List.of();
    }
}
