package com.zero.pool.domain.core;

import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.bets.CanonicalSelectionRef;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Aggregate maintaining total stake information and lifecycle metadata for a single betting pool.
 */
public class PoolLedger {

    private static final BigDecimal DEFAULT_COMMISSION_RATE = new BigDecimal("0.18");
    private static final String UNKNOWN_SELECTION = "UNKNOWN";

    private final String poolId;
    private final String poolType;
    private PoolStatus status;
    private BigDecimal totalStake;
    private final Map<String, BigDecimal> selectionTotals;
    private final Map<CanonicalSelectionRef, BigDecimal> selectionRefTotals;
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
                       Map<String, BigDecimal> selectionTotals,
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
        this.selectionRefTotals = new LinkedHashMap<>(selectionRefTotals(poolType, this.selectionTotals));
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
                                     Map<String, BigDecimal> selectionTotals,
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
        String key = selectionIndex > 0 ? String.valueOf(selectionIndex) : UNKNOWN_SELECTION;
        return recordExpandedStakes(Map.of(key, stake), stake, currency, recordedAt);
    }

    public PoolSnapshot recordExpandedStakes(Map<String, BigDecimal> selectionStakes,
                                             BigDecimal totalStake,
                                             String currency,
                                             Instant recordedAt) {
        Objects.requireNonNull(totalStake, "totalStake");
        if (totalStake.signum() <= 0) {
            throw new IllegalArgumentException("stake must be positive");
        }
        if (status != PoolStatus.ACTIVE) {
            throw new IllegalStateException("Pool %s is not active (status=%s)".formatted(poolId, status));
        }
        Map<String, BigDecimal> effectiveStakes = selectionStakes == null || selectionStakes.isEmpty()
                ? Map.of(UNKNOWN_SELECTION, totalStake)
                : selectionStakes;
        effectiveStakes.forEach((selectionKey, selectionStake) -> {
            if (selectionStake != null && selectionStake.signum() > 0) {
                selectionTotals.merge(normalizeSelectionKey(selectionKey), selectionStake, BigDecimal::add);
            }
        });
        this.totalStake = this.totalStake.add(totalStake);
        totalBets += 1;
        if (currency != null && !currency.isBlank()) {
            this.currency = normalizeCurrency(currency);
        }
        updatedAt = recordedAt == null ? Instant.now() : recordedAt;
        return snapshot();
    }

    public PoolSnapshot recordExpandedSelectionStakes(Map<CanonicalSelectionRef, BigDecimal> selectionStakes,
                                                      BigDecimal totalStake,
                                                      String currency,
                                                      Instant recordedAt) {
        Objects.requireNonNull(totalStake, "totalStake");
        if (totalStake.signum() <= 0) {
            throw new IllegalArgumentException("stake must be positive");
        }
        if (status != PoolStatus.ACTIVE) {
            throw new IllegalStateException("Pool %s is not active (status=%s)".formatted(poolId, status));
        }
        Map<CanonicalSelectionRef, BigDecimal> effectiveStakes = selectionStakes == null || selectionStakes.isEmpty()
                ? Map.of()
                : selectionStakes;
        if (effectiveStakes.isEmpty()) {
            selectionTotals.merge(UNKNOWN_SELECTION, totalStake, BigDecimal::add);
        } else {
            effectiveStakes.forEach((selectionRef, selectionStake) -> {
                if (selectionRef != null && selectionStake != null && selectionStake.signum() > 0) {
                    selectionRefTotals.merge(selectionRef, selectionStake, BigDecimal::add);
                    selectionTotals.merge(selectionKey(selectionRef), selectionStake, BigDecimal::add);
                }
            });
        }
        this.totalStake = this.totalStake.add(totalStake);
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
                Map.copyOf(selectionRefTotals),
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
                .filter(entry -> !UNKNOWN_SELECTION.equals(entry.getKey()))
                .collect(Collectors.toMap(
                        entry -> compatibilitySelectionIndex(entry.getKey()),
                        entry -> entry.getValue().setScale(2, RoundingMode.HALF_UP),
                        BigDecimal::add,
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

    public Map<String, BigDecimal> selectionTotals() {
        return Map.copyOf(selectionTotals);
    }

    public Map<CanonicalSelectionRef, BigDecimal> selectionRefTotals() {
        return Map.copyOf(selectionRefTotals);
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

    private static String normalizeSelectionKey(String value) {
        if (value == null || value.isBlank()) {
            return UNKNOWN_SELECTION;
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private String selectionKey(CanonicalSelectionRef selectionRef) {
        return poolType + ":" + selectionRef.display();
    }

    private static Map<CanonicalSelectionRef, BigDecimal> selectionRefTotals(String poolType,
                                                                            Map<String, BigDecimal> selectionTotals) {
        Map<CanonicalSelectionRef, BigDecimal> refTotals = new LinkedHashMap<>();
        if (selectionTotals == null || selectionTotals.isEmpty()) {
            return refTotals;
        }
        selectionTotals.forEach((selectionKey, total) -> parseSelectionRef(poolType, selectionKey)
                .ifPresent(selectionRef -> refTotals.merge(selectionRef, total, BigDecimal::add)));
        return refTotals;
    }

    private static java.util.Optional<CanonicalSelectionRef> parseSelectionRef(String poolType, String selectionKey) {
        if (selectionKey == null || selectionKey.isBlank() || UNKNOWN_SELECTION.equals(selectionKey)) {
            return java.util.Optional.empty();
        }
        String normalizedPoolType = poolType == null ? "" : poolType.trim().toUpperCase(Locale.ROOT);
        String normalizedSelection = selectionKey.trim().toUpperCase(Locale.ROOT);
        int separator = normalizedSelection.indexOf(':');
        String selectionType = separator > 0 ? normalizedSelection.substring(0, separator) : normalizedPoolType;
        String display = separator >= 0 && separator < normalizedSelection.length() - 1
                ? normalizedSelection.substring(separator + 1)
                : normalizedSelection;
        try {
            return switch (selectionType) {
                case "TIERCE", "QUARTET", "ROLL_WIN" -> java.util.Optional.of(CanonicalSelectionRef.ordered(masks(display, "-")));
                default -> java.util.Optional.of(CanonicalSelectionRef.unordered(masks(display, ",")));
            };
        } catch (IllegalArgumentException ex) {
            return java.util.Optional.empty();
        }
    }

    private static List<Long> masks(String display, String separator) {
        if (display == null || display.isBlank()) {
            return List.of();
        }
        String[] parts = display.split(java.util.regex.Pattern.quote(separator));
        List<Long> masks = new ArrayList<>(parts.length);
        for (String part : parts) {
            int runner = Integer.parseInt(part.trim());
            if (runner <= 0) {
                throw new IllegalArgumentException("runner must be positive");
            }
            masks.add(1L << (runner - 1));
        }
        return masks;
    }

    private static int compatibilitySelectionIndex(String selectionKey) {
        if (selectionKey == null || selectionKey.isBlank()) {
            return -1;
        }
        int separator = selectionKey.indexOf(':');
        if (separator >= 0 && separator < selectionKey.length() - 1) {
            String suffix = selectionKey.substring(separator + 1);
            if (suffix.chars().allMatch(Character::isDigit)) {
                return Integer.parseInt(suffix);
            }
        }
        try {
            return Integer.parseInt(selectionKey);
        } catch (NumberFormatException ignored) {
            int hashed = selectionKey.hashCode();
            if (hashed == Integer.MIN_VALUE) {
                return 1;
            }
            int positive = Math.abs(hashed);
            return positive == 0 ? 1 : positive;
        }
    }

    public void setCommissionRate(BigDecimal commissionRate) {
        if (commissionRate != null && commissionRate.compareTo(BigDecimal.ZERO) >= 0) {
            this.commissionRate = commissionRate;
        }
    }
}
