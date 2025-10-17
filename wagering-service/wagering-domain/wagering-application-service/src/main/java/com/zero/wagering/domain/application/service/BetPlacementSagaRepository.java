package com.zero.wagering.domain.application.service;

import java.util.Optional;

/**
 * Persistence boundary for bet placement saga snapshots.
 */
public interface BetPlacementSagaRepository {

    void save(BetPlacementSaga saga);

    Optional<BetPlacementSaga> findByRequestId(String requestId);

    Optional<BetPlacementSaga> findByTicketId(String ticketId);
}
