package com.zero.pool.domain.application.service;

import com.zero.common.domain.events.bets.BetPlacedData;

import java.util.Optional;

public interface PendingBetRepository {

    void save(BetPlacedData betPlacedData);

    Optional<BetPlacedData> findByBetId(String betId);

    Optional<BetPlacedData> findByTicketId(String ticketId);

    void delete(String betId);
}
