package com.zero.pool.domain.application.service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

public class PoolReconciliationService {

    private final PoolReconciliationViewRepository viewRepository;
    private final Clock clock;

    public PoolReconciliationService(PoolReconciliationViewRepository viewRepository, Clock clock) {
        this.viewRepository = Objects.requireNonNull(viewRepository, "viewRepository");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public PoolReconciliationService(PoolReconciliationViewRepository viewRepository) {
        this(viewRepository, Clock.systemUTC());
    }

    public List<PoolReconciliationRecord> reconcileRace(String raceId) {
        Instant now = clock.instant();
        return viewRepository.findByRaceId(Objects.requireNonNull(raceId, "raceId")).stream()
                .map(view -> new PoolReconciliationRecord(view.oddsView(), view.expiresAt().isBefore(now)))
                .toList();
    }

    public void purgeExpired() {
        viewRepository.purgeExpired(clock.instant());
    }

    public record PoolReconciliationRecord(PoolOddsView oddsView, boolean stale) {
    }
}
