package com.zero.pool.messaging;

import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.pool.domain.application.service.PendingBetRepository;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
class InMemoryPendingBetRepository implements PendingBetRepository {

    private final Map<String, BetPlacedData> storage = new ConcurrentHashMap<>();

    @Override
    public void save(BetPlacedData betPlacedData) {
        storage.put(betPlacedData.betId(), betPlacedData);
    }

    @Override
    public Optional<BetPlacedData> findByBetId(String betId) {
        return Optional.ofNullable(storage.get(betId));
    }

    @Override
    public void delete(String betId) {
        storage.remove(betId);
    }
}
