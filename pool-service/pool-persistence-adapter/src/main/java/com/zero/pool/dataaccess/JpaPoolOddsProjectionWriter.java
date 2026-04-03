package com.zero.pool.dataaccess;

import com.zero.pool.domain.application.service.PoolOddsProjectionWriter;
import com.zero.pool.domain.application.service.PoolOddsView;
import com.zero.pool.domain.application.service.PoolReconciliationView;
import com.zero.pool.domain.application.service.PoolReconciliationViewRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
@Primary
class JpaPoolOddsProjectionWriter implements PoolOddsProjectionWriter, PoolReconciliationViewRepository {

    private final PoolOddsProjectionJpaRepository repository;
    private final Duration ttl;
    private final Clock clock;

    JpaPoolOddsProjectionWriter(PoolOddsProjectionJpaRepository repository,
                                @Value("${pool.reconciliation.ttl:PT1H}") Duration ttl,
                                Clock clock) {
        this.repository = repository;
        this.ttl = ttl;
        this.clock = clock;
    }

    @Override
    public void write(PoolOddsView view) {
        Instant expiresAt = view.updatedAt().plus(ttl);
        PoolOddsProjectionEntity entity = new PoolOddsProjectionEntity(
                view.poolId(),
                view.raceId(),
                view.poolType(),
                view.grossAmount(),
                view.netAmount(),
                view.currency(),
                view.estimatedDividends(),
                view.updatedAt(),
                expiresAt
        );
        repository.save(entity);
    }

    @Override
    public Optional<PoolOddsView> find(String poolId) {
        return repository.findById(poolId).map(PoolOddsProjectionEntity::toView);
    }

    @Override
    public List<PoolReconciliationView> findByRaceId(String raceId) {
        return repository.findByRaceId(raceId).stream()
                .map(entity -> new PoolReconciliationView(entity.toView(), entity.getExpiresAt()))
                .toList();
    }

    @Override
    public void purgeExpired(Instant now) {
        repository.deleteByExpiresAtBefore(now);
    }

    @Scheduled(fixedDelayString = "${pool.reconciliation.purge-interval:PT30M}")
    void scheduledPurge() {
        purgeExpired(clock.instant());
    }
}
