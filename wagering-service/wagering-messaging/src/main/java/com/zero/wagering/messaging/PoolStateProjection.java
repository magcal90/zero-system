package com.zero.wagering.messaging;

import com.zero.wagering.domain.application.service.PoolAvailabilityService;
import com.zero.wagering.domain.application.service.PoolAvailabilitySnapshotRepository;
import com.zero.wagering.domain.application.service.PoolAvailabilityStatus;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Event-driven projection of pool states maintained from pool and race lifecycle events.
 */
@Component
class PoolStateProjection implements PoolAvailabilityService {

    private static final Logger log = LoggerFactory.getLogger(PoolStateProjection.class);

    private final PoolAvailabilitySnapshotRepository snapshotRepository;
    private final Map<String, PoolAvailabilityStatus> states = new ConcurrentHashMap<>();

    PoolStateProjection(PoolAvailabilitySnapshotRepository snapshotRepository) {
        this.snapshotRepository = snapshotRepository;
    }

    @PostConstruct
    void loadSnapshot() {
        List<PoolAvailabilityStatus> snapshots = snapshotRepository.findAll();
        snapshots.forEach(status -> states.put(status.poolId(), status));
        if (!snapshots.isEmpty()) {
            log.info("Loaded {} pool availability snapshots", snapshots.size());
        }
    }

    void markActive(String poolId, String raceId, Instant closeAt) {
        PoolAvailabilityStatus status = PoolAvailabilityStatus.open(poolId, raceId, closeAt);
        states.put(poolId, status);
        snapshotRepository.save(status);
        log.debug("Pool {} marked ACTIVE for race {}", poolId, raceId);
    }

    void markClosed(String poolId, String raceId, Instant closedAt) {
        PoolAvailabilityStatus status = PoolAvailabilityStatus.closed(poolId, raceId, closedAt);
        states.put(poolId, status);
        snapshotRepository.save(status);
        log.debug("Pool {} marked CLOSED for race {}", poolId, raceId);
    }

    void closePoolsForRace(String raceId, Instant closedAt) {
        List<PoolAvailabilityStatus> updated = new ArrayList<>();
        states.forEach((poolId, status) -> {
            if (raceId.equals(status.raceId()) && status.acceptingBets()) {
                PoolAvailabilityStatus closed = PoolAvailabilityStatus.closed(poolId, raceId, closedAt);
                states.put(poolId, closed);
                updated.add(closed);
            }
        });
        persistBatch(updated);
    }

    void closePools(Iterable<String> poolIds, String raceId, Instant closedAt) {
        List<PoolAvailabilityStatus> updated = new ArrayList<>();
        for (String poolId : poolIds) {
            PoolAvailabilityStatus closed = PoolAvailabilityStatus.closed(poolId, raceId, closedAt);
            states.put(poolId, closed);
            updated.add(closed);
        }
        persistBatch(updated);
    }

    private void persistBatch(Collection<PoolAvailabilityStatus> statuses) {
        if (statuses.isEmpty()) {
            return;
        }
        snapshotRepository.saveAll(statuses);
    }

    @Override
    public PoolAvailabilityStatus getAvailability(String poolId) {
        return states.get(poolId);
    }
}
