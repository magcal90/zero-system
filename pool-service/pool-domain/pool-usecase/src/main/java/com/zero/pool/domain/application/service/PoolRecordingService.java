package com.zero.pool.domain.application.service;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetSelectionExpander;
import com.zero.common.domain.bets.CanonicalSelectionRef;
import com.zero.common.domain.bets.ExpandedSelection;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.pool.PoolUpdatedData;
import com.zero.pool.domain.core.PoolLedger;
import com.zero.pool.domain.core.PoolSnapshot;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Application service responsible for updating pool ledgers when bets are placed.
 */
public class PoolRecordingService {

    private static final String EVENT_TYPE_POOL_UPDATED = "pool.updated.v1";
    private static final String UNKNOWN_SELECTION = "UNKNOWN";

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
        List<ExpandedSelection> expandedSelections = expand(selection);
        Map<CanonicalSelectionRef, BigDecimal> expandedStakeShares = stakeShares(expandedSelections, stake);
        PoolSnapshot snapshot = ledger.recordExpandedSelectionStakes(
                expandedStakeShares,
                stake,
                betPlaced.currency(),
                Instant.now(clock)
        );
        poolRepository.save(ledger);

        publishSnapshot(snapshot);
        String primarySelectionKey = expandedSelections.isEmpty()
                ? UNKNOWN_SELECTION
                : expandedSelections.getFirst().selectionKey();
        CanonicalSelectionRef primarySelectionRef = expandedSelections.isEmpty()
                ? null
                : expandedSelections.getFirst().selectionRef();
        int selectionIndex = compatibilitySelectionIndex(primarySelectionKey);
        BigDecimal selectionTotal = !UNKNOWN_SELECTION.equals(primarySelectionKey)
                ? snapshot.selectionTotals().getOrDefault(primarySelectionKey, BigDecimal.ZERO)
                : BigDecimal.ZERO;
        return new PoolRecordResult(snapshot, selectionIndex, primarySelectionKey, primarySelectionRef, selectionTotal);
    }

    private List<ExpandedSelection> expand(BetSelection selection) {
        if (selection == null) {
            return List.of();
        }
        List<ExpandedSelection> expanded = BetSelectionExpander.expand(selection);
        return expanded == null ? List.of() : expanded;
    }

    private Map<CanonicalSelectionRef, BigDecimal> stakeShares(List<ExpandedSelection> expandedSelections, BigDecimal stake) {
        if (expandedSelections.isEmpty()) {
            return Map.of();
        }
        BigDecimal share = stake.divide(BigDecimal.valueOf(expandedSelections.size()), 6, RoundingMode.HALF_UP);
        Map<CanonicalSelectionRef, BigDecimal> shares = new LinkedHashMap<>();
        for (ExpandedSelection expandedSelection : expandedSelections) {
            shares.merge(expandedSelection.selectionRef(), share, BigDecimal::add);
        }
        return shares;
    }

    private void publishSnapshot(PoolSnapshot snapshot) {
        PoolUpdatedData payload = new PoolUpdatedData(
                snapshot.poolId(),
                snapshot.poolType(),
                snapshot.totalStake(),
                new LinkedHashMap<>(snapshot.selectionTotals()),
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
                                   String selectionKey,
                                   CanonicalSelectionRef selectionRef,
                                   BigDecimal selectionTotal) {

        public PoolRecordResult(PoolSnapshot snapshot,
                                int selectionIndex,
                                String selectionKey,
                                BigDecimal selectionTotal) {
            this(snapshot, selectionIndex, selectionKey, null, selectionTotal);
        }
    }

    private int compatibilitySelectionIndex(String selectionKey) {
        if (selectionKey == null || selectionKey.isBlank() || UNKNOWN_SELECTION.equals(selectionKey)) {
            return -1;
        }
        int separator = selectionKey.indexOf(':');
        if (separator >= 0 && separator < selectionKey.length() - 1) {
            String suffix = selectionKey.substring(separator + 1);
            if (suffix.chars().allMatch(Character::isDigit)) {
                return Integer.parseInt(suffix);
            }
        }
        int hashed = selectionKey.hashCode();
        if (hashed == Integer.MIN_VALUE) {
            return 1;
        }
        int positive = Math.abs(hashed);
        return positive == 0 ? 1 : positive;
    }
}
