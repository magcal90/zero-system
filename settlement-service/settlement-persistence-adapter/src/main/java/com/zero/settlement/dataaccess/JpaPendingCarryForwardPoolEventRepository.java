package com.zero.settlement.dataaccess;

import com.zero.settlement.domain.application.service.carryforward.CarryForwardPoolAvailabilityUpdateCommand;
import com.zero.settlement.domain.application.service.carryforward.PendingCarryForwardPoolEvent;
import com.zero.settlement.domain.application.service.carryforward.PendingCarryForwardPoolEventRepository;
import org.springframework.stereotype.Repository;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Repository
class JpaPendingCarryForwardPoolEventRepository implements PendingCarryForwardPoolEventRepository {

    private final PendingCarryForwardPoolEventJpaRepository repository;
    private final Clock clock = Clock.systemUTC();

    JpaPendingCarryForwardPoolEventRepository(PendingCarryForwardPoolEventJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<PendingCarryForwardPoolEvent> findByRaceIdAndPoolType(String raceId, String poolType) {
        return repository.findById(new PendingCarryForwardPoolEventId(raceId, canonical(poolType))).map(this::toDomain);
    }

    @Override
    public List<PendingCarryForwardPoolEvent> findByRaceId(String raceId) {
        return repository.findByRaceId(raceId).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public void save(PendingCarryForwardPoolEvent event) {
        Instant now = clock.instant();
        Instant createdAt = repository.findById(new PendingCarryForwardPoolEventId(event.raceId(), event.poolType()))
                .map(PendingCarryForwardPoolEventEntity::getCreatedAt)
                .orElse(now);
        repository.save(new PendingCarryForwardPoolEventEntity(
                event.raceId(),
                event.poolType(),
                event.availability().name(),
                event.sourceOccurredAt(),
                createdAt,
                now
        ));
    }

    @Override
    public void deleteByRaceIdAndPoolType(String raceId, String poolType) {
        repository.deleteById(new PendingCarryForwardPoolEventId(raceId, canonical(poolType)));
    }

    private PendingCarryForwardPoolEvent toDomain(PendingCarryForwardPoolEventEntity entity) {
        return new PendingCarryForwardPoolEvent(
                entity.getRaceId(),
                entity.getPoolType(),
                CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability.valueOf(entity.getPoolAvailability()),
                entity.getSourceOccurredAt()
        );
    }

    private String canonical(String poolType) {
        return poolType.trim().toUpperCase(Locale.ROOT);
    }
}
