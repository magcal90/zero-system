package com.zero.pool.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.race.RaceClosedData;
import com.zero.pool.domain.core.PoolDefinition;
import com.zero.pool.domain.core.PoolLedger;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Handles lifecycle events (e.g. race closure) that affect pool state.
 */
public class PoolLifecycleService {

    private static final Logger LOGGER = LoggerFactory.getLogger(PoolLifecycleService.class);
    private static final String EVENT_TYPE_POOL_SNAPSHOT = "pool.snapshot.v1";

    private final PoolRepository poolRepository;
    private final PoolEventGateway eventGateway;
    private final PoolDefinitionRepository definitionRepository;
    private final Clock clock;

    public PoolLifecycleService(PoolRepository poolRepository,
                                PoolEventGateway eventGateway,
                                PoolDefinitionRepository definitionRepository,
                                Clock clock) {
        this.poolRepository = poolRepository;
        this.eventGateway = eventGateway;
        this.definitionRepository = definitionRepository;
        this.clock = clock;
    }

    public PoolLifecycleService(PoolRepository poolRepository,
                                PoolEventGateway eventGateway,
                                PoolDefinitionRepository definitionRepository) {
        this(poolRepository, eventGateway, definitionRepository, Clock.systemUTC());
    }

    public void lockPools(RaceClosedData raceClosed) {
        Instant snapshotAt = Optional.ofNullable(raceClosed.closedAt()).orElseGet(() -> Instant.now(clock));
        List<String> poolIds = resolvePoolIds(raceClosed);
        if (poolIds.isEmpty()) {
            LOGGER.debug("Race {} closed with no pools available in pool-service", raceClosed.raceId());
            return;
        }
        for (String poolId : poolIds) {
            poolRepository.findByPoolId(poolId).ifPresentOrElse(
                    ledger -> publishSnapshot(raceClosed, snapshotAt, poolId, ledger),
                    () -> LOGGER.warn("RaceClosed for race {} referenced unknown pool {}", raceClosed.raceId(), poolId)
            );
            definitionRepository.findByPoolId(poolId).ifPresent(definition -> {
                definition.lock();
                definitionRepository.save(definition);
            });
        }
    }

    private List<String> resolvePoolIds(RaceClosedData raceClosed) {
        if (!raceClosed.poolIds().isEmpty()) {
            return raceClosed.poolIds();
        }
        return definitionRepository.findByRaceId(raceClosed.raceId()).stream()
                .map(PoolDefinition::poolId)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new))
                .stream()
                .toList();
    }

    private void publishSnapshot(RaceClosedData raceClosed,
                                 Instant snapshotAt,
                                 String poolId,
                                 PoolLedger ledger) {
        try {
            PoolSnapshotData payload = ledger.lock(raceClosed.raceId(), snapshotAt);
            poolRepository.save(ledger);
            EventEnvelope<PoolSnapshotData> envelope = new EventEnvelope<>(
                    UUID.randomUUID().toString(),
                    EVENT_TYPE_POOL_SNAPSHOT,
                    "v1",
                    snapshotAt,
                    poolId,
                    "pool-service",
                    payload
            );
            eventGateway.publishPoolSnapshot(envelope);
        } catch (IllegalStateException ex) {
            LOGGER.warn("Unable to lock pool {} for race {}: {}", poolId, raceClosed.raceId(), ex.getMessage());
        }
    }
}
