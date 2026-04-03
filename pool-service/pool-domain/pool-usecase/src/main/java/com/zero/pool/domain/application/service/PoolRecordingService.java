package com.zero.pool.domain.application.service;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.SelectionIndexResolver;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.pool.PoolUpdatedData;
import com.zero.pool.domain.core.PoolLedger;
import com.zero.pool.domain.core.PoolSnapshot;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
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

    public PoolRecordResult record(BetPlacedData betPlaced) {
        String poolId = betPlaced.poolId();
        BetSelection selection = betPlaced.selection();
        String poolType = selection != null && selection.poolType() != null
                ? selection.poolType().name()
                : "UNKNOWN";

        PoolLedger ledger = poolRepository.findByPoolId(poolId)
                .orElseGet(() -> PoolLedger.create(poolId, poolType));

        BigDecimal stake = Optional.ofNullable(betPlaced.totalStake()).orElse(BigDecimal.ZERO);
        int selectionIndex = SelectionIndexResolver.resolve(selection).orElse(-1);
        PoolSnapshot snapshot = ledger.recordStake(
                selectionIndex,
                stake,
                betPlaced.currency(),
                Instant.now(clock)
        );
        poolRepository.save(ledger);

        publishSnapshot(snapshot);
        BigDecimal selectionTotal = selectionIndex >= 0
                ? snapshot.selectionTotals().getOrDefault(selectionIndex, BigDecimal.ZERO)
                : BigDecimal.ZERO;
        return new PoolRecordResult(snapshot, selectionIndex, selectionTotal);
    }

    private void publishSnapshot(PoolSnapshot snapshot) {
        PoolUpdatedData payload = new PoolUpdatedData(
                snapshot.poolId(),
                snapshot.poolType(),
                snapshot.totalStake(),
                snapshot.selectionTotals().entrySet().stream()
                        .collect(java.util.stream.Collectors.toMap(
                                entry -> String.valueOf(entry.getKey()),
                                Map.Entry::getValue,
                                (left, right) -> left,
                                java.util.LinkedHashMap::new
                        )),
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

    public record PoolRecordResult(PoolSnapshot snapshot,
                                   int selectionIndex,
                                   BigDecimal selectionTotal) {
    }
}
