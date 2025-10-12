package com.zero.pool.domain.application.service;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.pool.PoolUpdatedData;
import com.zero.pool.domain.core.PoolLedger;
import com.zero.pool.domain.core.PoolSnapshot;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Application service responsible for updating pool ledgers when bets are placed.
 */
public class PoolRecordingService {

    private static final String EVENT_TYPE_POOL_UPDATED = "pool.updated.v1";

    private final PoolRepository poolRepository;
    private final PoolEventGateway eventGateway;
    private final Clock clock;

    public PoolRecordingService(PoolRepository poolRepository,
                                PoolEventGateway eventGateway,
                                Clock clock) {
        this.poolRepository = poolRepository;
        this.eventGateway = eventGateway;
        this.clock = clock;
    }

    public PoolRecordingService(PoolRepository poolRepository,
                                PoolEventGateway eventGateway) {
        this(poolRepository, eventGateway, Clock.systemUTC());
    }

    public PoolSnapshot record(BetPlacedData betPlaced) {
        String poolId = betPlaced.poolId();
        BetSelection selection = betPlaced.selection();
        String poolType = selection != null && selection.poolType() != null
                ? selection.poolType().name()
                : "UNKNOWN";

        PoolLedger ledger = poolRepository.findByPoolId(poolId)
                .orElseGet(() -> PoolLedger.create(poolId, poolType));

        BigDecimal stake = Optional.ofNullable(betPlaced.totalStake()).orElse(BigDecimal.ZERO);
        PoolSnapshot snapshot = ledger.recordStake(deriveSelectionKey(selection), stake);
        poolRepository.save(ledger);

        publishSnapshot(snapshot);
        return snapshot;
    }

    private void publishSnapshot(PoolSnapshot snapshot) {
        PoolUpdatedData payload = new PoolUpdatedData(
                snapshot.poolId(),
                snapshot.poolType(),
                snapshot.totalStake(),
                snapshot.selectionTotals(),
                snapshot.updatedAt()
        );
        EventEnvelope<PoolUpdatedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                EVENT_TYPE_POOL_UPDATED,
                "v1",
                Instant.now(clock),
                snapshot.poolId(),
                "pool-service",
                payload
        );
        eventGateway.publishPoolUpdated(envelope);
    }

    private String deriveSelectionKey(BetSelection selection) {
        if (selection == null) {
            return "UNKNOWN";
        }
        return selection.placeMasks() == null || selection.placeMasks().isEmpty()
                ? selection.poolType().name()
                : selection.placeMasks().toString();
    }
}
