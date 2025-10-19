package com.zero.pool.messaging;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

/**
 * Lightweight in-memory state store keeping running pool totals. In production this should
 * be backed by a durable repository implementation.
 */
@Component
class PoolRegistrationStateStore {

    private final ConcurrentMap<String, PoolAggregate> aggregates = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, String> betIndex = new ConcurrentHashMap<>();

    PoolUpdateResult register(String betId,
                              String poolId,
                              BetPoolType product,
                              List<BetSelection> selections,
                              BigDecimal totalStake,
                              String currency,
                              Instant occurredAt) {
        if (betId == null || betId.isBlank()) {
            return PoolUpdateResult.rejected("INVALID_BET", "betId is required");
        }
        if (totalStake == null || totalStake.signum() <= 0) {
            return PoolUpdateResult.rejected("INVALID_STAKE", "totalStake must be positive");
        }
        String existingPool = betIndex.putIfAbsent(betId, poolId);
        if (existingPool != null && !existingPool.equals(poolId)) {
            return PoolUpdateResult.rejected("DUPLICATE_BET", "Bet already registered against pool " + existingPool);
        } else if (existingPool != null) {
            return PoolUpdateResult.rejected("DUPLICATE_BET", "Bet already registered");
        }

        PoolAggregate aggregate = aggregates.compute(poolId, (key, current) -> {
            PoolAggregate updated = current == null ? new PoolAggregate(poolId, product) : current;
            updated.addStake(betId, selections, totalStake, currency, occurredAt);
            return updated;
        });

        String selectionKey = aggregate.selectionKeyFor(firstSelection(selections));
        BigDecimal selectionTotal = selectionKey != null
                ? aggregate.selectionTotals().getOrDefault(selectionKey, BigDecimal.ZERO)
                : BigDecimal.ZERO;

        return PoolUpdateResult.accepted(aggregate, selectionKey, selectionTotal);
    }

    private BetSelection firstSelection(List<BetSelection> selections) {
        if (selections == null || selections.isEmpty()) {
            return null;
        }
        return selections.get(0);
    }

    static final class PoolAggregate {
        private final String poolId;
        private BetPoolType product;
        private BigDecimal grossPool = BigDecimal.ZERO;
        private final Map<String, BigDecimal> selectionTotals = new ConcurrentHashMap<>();
        private final Set<String> betIds = ConcurrentHashMap.newKeySet();
        private String currency;
        private Instant updatedAt;

        PoolAggregate(String poolId, BetPoolType product) {
            this.poolId = poolId;
            this.product = product;
        }

        void addStake(String betId,
                      List<BetSelection> selections,
                      BigDecimal totalStake,
                      String currency,
                      Instant occurredAt) {
            grossPool = grossPool.add(totalStake);
            betIds.add(betId);
            this.currency = currency;
            this.updatedAt = occurredAt;
            if (selections != null) {
                for (BetSelection selection : selections) {
                    String key = toSelectionKey(selection);
                    selectionTotals.merge(key, totalStake, BigDecimal::add);
                    if (selection.poolType() != null) {
                        product = selection.poolType();
                    }
                }
            }
        }

        BigDecimal grossPool() {
            return grossPool.setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal netPool() {
            // commission handling TBD; assume 0 for now
            return grossPool();
        }

        String poolId() {
            return poolId;
        }

        BetPoolType product() {
            return product;
        }

        String currency() {
            return currency;
        }

        Instant updatedAt() {
            return updatedAt;
        }

        Map<String, BigDecimal> selectionTotals() {
            return selectionTotals;
        }

        List<SelectionStake> topSelections(int limit) {
            return selectionTotals.entrySet().stream()
                    .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                    .limit(limit)
                    .map(entry -> new SelectionStake(entry.getKey(), entry.getValue().setScale(2, RoundingMode.HALF_UP)))
                    .collect(Collectors.toCollection(ArrayList::new));
        }

        String selectionKeyFor(BetSelection selection) {
            return selection == null ? null : toSelectionKey(selection);
        }

        private String toSelectionKey(BetSelection selection) {
            StringBuilder builder = new StringBuilder();
            builder.append(selection.poolType() != null ? selection.poolType().name() : "UNKNOWN");
            builder.append('|').append(selection.selectionFormat() != null ? selection.selectionFormat().name() : "UNKNOWN");
            builder.append('|');
            List<Long> masks = selection.placeMasks() != null ? selection.placeMasks() : Collections.emptyList();
            for (int i = 0; i < masks.size(); i++) {
                builder.append("0x").append(Long.toHexString(masks.get(i)));
                if (i < masks.size() - 1) {
                    builder.append(',');
                }
            }
            if (selection.lineCount() != null) {
                builder.append("|lines=").append(selection.lineCount());
            }
            return builder.toString();
        }
    }

    record SelectionStake(String selectionKey, BigDecimal totalStake) {
    }

    enum Status { ACCEPTED, REJECTED }

    record PoolUpdateResult(Status status,
                            PoolAggregate aggregate,
                            String selectionKey,
                            BigDecimal selectionTotal,
                            String reason,
                            String description) {
        static PoolUpdateResult accepted(PoolAggregate aggregate, String selectionKey, BigDecimal selectionTotal) {
            return new PoolUpdateResult(Status.ACCEPTED, aggregate, selectionKey, selectionTotal, null, null);
        }

        static PoolUpdateResult rejected(String reason, String description) {
            return new PoolUpdateResult(Status.REJECTED, null, null, null, reason, description);
        }
    }
}
