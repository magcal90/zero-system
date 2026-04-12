package com.zero.pool.domain.core;

import com.zero.common.domain.events.pool.PoolSnapshotData;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Aggregate maintaining total stake information and lifecycle metadata for a single betting pool.
 */
public class PoolLedger {

    private static final BigDecimal DEFAULT_COMMISSION_RATE = new BigDecimal("0.18");
    private static final int UNKNOWN_SELECTION = -1;

    private final String poolId;
    private final String poolType;
    private PoolStatus status;
    private BigDecimal totalStake;
    private final Map<Integer, BigDecimal> selectionTotals;
    private Instant updatedAt;
    private long totalBets;
    private String raceId;
    private String currency;
    private BigDecimal commissionRate;
    private Instant lockedAt;

    private PoolLedger(String poolId,
                       String poolType,
                       PoolStatus status,
                       BigDecimal totalStake,
                       Map<Integer, BigDecimal> selectionTotals,
                       long totalBets,
                       String raceId,
                       String currency,
                       BigDecimal commissionRate,
                       Instant updatedAt,
                       Instant lockedAt) {
        this.poolId = Objects.requireNonNull(poolId, "poolId");
        this.poolType = Objects.requireNonNull(poolType, "poolType");
        this.status = status == null ? PoolStatus.ACTIVE : status;
        this.totalStake = totalStake == null ? BigDecimal.ZERO : totalStake;
        this.selectionTotals = new LinkedHashMap<>(selectionTotals == null ? Map.of() : selectionTotals);
        this.totalBets = Math.max(0L, totalBets);
        this.raceId = raceId;
        this.currency = normalizeCurrency(currency);
        this.commissionRate = commissionRate == null ? DEFAULT_COMMISSION_RATE : commissionRate;
        this.updatedAt = updatedAt == null ? Instant.now() : updatedAt;
        this.lockedAt = lockedAt;
    }

    public static PoolLedger create(String poolId, String poolType) {
        return new PoolLedger(poolId, poolType, PoolStatus.ACTIVE, BigDecimal.ZERO, Map.of(),
                0L, null, null, DEFAULT_COMMISSION_RATE, Instant.now(), null);
    }

    public static PoolLedger restore(String poolId,
                                     String poolType,
                                     BigDecimal totalStake,
                                     Map<Integer, BigDecimal> selectionTotals,
                                     long totalBets,
                                     PoolStatus status,
                                     String raceId,
                                     String currency,
                                     BigDecimal commissionRate,
                                     Instant updatedAt,
                                     Instant lockedAt) {
        return new PoolLedger(poolId, poolType, status, totalStake, selectionTotals, totalBets,
                raceId, currency, commissionRate, updatedAt, lockedAt);
    }

    public PoolSnapshot recordStake(int selectionIndex,
                                    BigDecimal stake,
                                    String currency,
                                    Instant recordedAt) {
        Objects.requireNonNull(stake, "stake");
        if (stake.signum() <= 0) {
            throw new IllegalArgumentException("stake must be positive");
        }
        if (status != PoolStatus.ACTIVE) {
            throw new IllegalStateException("Pool %s is not active (status=%s)".formatted(poolId, status));
        }
        int key = selectionIndex > 0 ? selectionIndex : UNKNOWN_SELECTION;
        selectionTotals.merge(key, stake, BigDecimal::add);
        totalStake = totalStake.add(stake);
        totalBets += 1;
        if (currency != null && !currency.isBlank()) {
            this.currency = normalizeCurrency(currency);
        }
        updatedAt = recordedAt == null ? Instant.now() : recordedAt;
        return snapshot();
    }

    public PoolSnapshot snapshot() {
        return new PoolSnapshot(
                poolId,
                poolType,
                status,
                totalStake,
                Map.copyOf(selectionTotals),
                totalBets,
                currency,
                commissionRate,
                raceId,
                updatedAt,
                lockedAt
        );
    }

    public PoolSnapshotData lock(String raceId, Instant when) {
        if (status == PoolStatus.LOCKED) {
            return toSnapshotData(when);
        }
        status = PoolStatus.LOCKED;
        this.raceId = raceId != null ? raceId : this.raceId;
        lockedAt = when;
        updatedAt = when != null ? when : Instant.now();
        return toSnapshotData(updatedAt);
    }

    public PoolSnapshotData toSnapshotData(Instant snapshotAt) {
        if (raceId == null || raceId.isBlank()) {
            throw new IllegalStateException("Pool %s missing raceId for snapshot".formatted(poolId));
        }
        Instant effectiveAt = snapshotAt != null ? snapshotAt : Instant.now();
        BigDecimal gross = totalStake.setScale(2, RoundingMode.HALF_UP);
        BigDecimal rate = commissionRate == null ? BigDecimal.ZERO : commissionRate;
        BigDecimal net = gross.subtract(gross.multiply(rate)).setScale(2, RoundingMode.HALF_UP);
        Map<Integer, BigDecimal> publishedTotals = selectionTotals.entrySet().stream()
                .filter(entry -> entry.getKey() != UNKNOWN_SELECTION)
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> entry.getValue().setScale(2, RoundingMode.HALF_UP),
                        (left, right) -> left,
                        LinkedHashMap::new
                ));
        return new PoolSnapshotData(
                poolId,
                raceId,
                poolType,
                gross,
                net,
                publishedTotals,
                status.name(),
                effectiveAt,
                totalBets,
                currency,
                commissionRate
        );
    }

    public PoolStatus status() {
        return status;
    }

    public long totalBets() {
        return totalBets;
    }

    public Map<Integer, BigDecimal> selectionTotals() {
        return Map.copyOf(selectionTotals);
    }

    public BigDecimal totalStake() {
        return totalStake;
    }

    public String poolId() {
        return poolId;
    }

    public String poolType() {
        return poolType;
    }

    public String raceId() {
        return raceId;
    }

    public String currency() {
        return currency;
    }

    public BigDecimal commissionRate() {
        return commissionRate;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    public Instant lockedAt() {
        return lockedAt;
    }

    private static String normalizeCurrency(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }

    public void setCommissionRate(BigDecimal commissionRate) {
        if (commissionRate != null && commissionRate.compareTo(BigDecimal.ZERO) >= 0) {
            this.commissionRate = commissionRate;
        }
    }
}
