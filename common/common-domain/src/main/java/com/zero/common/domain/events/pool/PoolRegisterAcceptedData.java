package com.zero.common.domain.events.pool;

import com.zero.common.domain.bets.CanonicalSelectionRef;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Event payload emitted when a bet is accepted into a pool.
 */
public record PoolRegisterAcceptedData(String betId,
                                       String ticketId,
                                       String poolId,
                                       String poolType,
                                       String accountId,
                                       String currency,
                                       int selectionIndex,
                                       String selectionKey,
                                       long selectionMask1,
                                       long selectionMask2,
                                       long selectionMask3,
                                       long selectionMask4,
                                       BigDecimal totalStake,
                                       BigDecimal grossPool,
                                       BigDecimal netPool,
                                       Instant registeredAt,
                                       List<SelectionStake> topSelections) {

    public PoolRegisterAcceptedData {
        Objects.requireNonNull(betId, "betId");
        Objects.requireNonNull(ticketId, "ticketId");
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(poolType, "poolType");
        Objects.requireNonNull(totalStake, "totalStake");
        Objects.requireNonNull(grossPool, "grossPool");
        Objects.requireNonNull(netPool, "netPool");
        Objects.requireNonNull(registeredAt, "registeredAt");
        topSelections = topSelections == null ? List.of() : List.copyOf(topSelections);
        if (selectionIndex < 0) {
            throw new IllegalArgumentException("selectionIndex must be non-negative");
        }
        selectionKey = selectionKey == null || selectionKey.isBlank() ? null : selectionKey.trim().toUpperCase(java.util.Locale.ROOT);
        if (currency != null && currency.length() != 3) {
            throw new IllegalArgumentException("currency must be 3-letter ISO code");
        }
    }

    public PoolRegisterAcceptedData(String betId,
                                    String ticketId,
                                    String poolId,
                                    String poolType,
                                    String accountId,
                                    String currency,
                                    int selectionIndex,
                                    String selectionKey,
                                    BigDecimal totalStake,
                                    BigDecimal grossPool,
                                    BigDecimal netPool,
                                    Instant registeredAt,
                                    List<SelectionStake> topSelections) {
        this(betId, ticketId, poolId, poolType, accountId, currency, selectionIndex, selectionKey,
                mask(selectionKey, 1), mask(selectionKey, 2), mask(selectionKey, 3), mask(selectionKey, 4),
                totalStake, grossPool, netPool, registeredAt, topSelections);
    }

    public PoolRegisterAcceptedData(String betId,
                                    String ticketId,
                                    String poolId,
                                    String poolType,
                                    String accountId,
                                    String currency,
                                    int selectionIndex,
                                    BigDecimal totalStake,
                                    BigDecimal grossPool,
                                    BigDecimal netPool,
                                    Instant registeredAt,
                                    List<SelectionStake> topSelections) {
        this(betId, ticketId, poolId, poolType, accountId, currency, selectionIndex, null,
                totalStake, grossPool, netPool, registeredAt, topSelections);
    }

    public static PoolRegisterAcceptedData withSelectionRef(String betId,
                                                            String ticketId,
                                                            String poolId,
                                                            String poolType,
                                                            String accountId,
                                                            String currency,
                                                            int selectionIndex,
                                                            String selectionKey,
                                                            CanonicalSelectionRef selectionRef,
                                                            BigDecimal totalStake,
                                                            BigDecimal grossPool,
                                                            BigDecimal netPool,
                                                            Instant registeredAt,
                                                            List<SelectionStake> topSelections) {
        return new PoolRegisterAcceptedData(
                betId,
                ticketId,
                poolId,
                poolType,
                accountId,
                currency,
                selectionIndex,
                selectionKey,
                mask(selectionRef, 1),
                mask(selectionRef, 2),
                mask(selectionRef, 3),
                mask(selectionRef, 4),
                totalStake,
                grossPool,
                netPool,
                registeredAt,
                topSelections
        );
    }

    public record SelectionStake(String selectionKey,
                                 long selectionMask1,
                                 long selectionMask2,
                                 long selectionMask3,
                                 long selectionMask4,
                                 BigDecimal totalStake) {
        public SelectionStake {
            Objects.requireNonNull(selectionKey, "selectionKey");
            Objects.requireNonNull(totalStake, "totalStake");
        }

        public SelectionStake(String selectionKey, BigDecimal totalStake) {
            this(selectionKey, mask(selectionKey, 1), mask(selectionKey, 2), mask(selectionKey, 3), mask(selectionKey, 4), totalStake);
        }
    }

    private static long mask(String selectionKey, int position) {
        return CanonicalSelectionRef.fromSelectionKey(selectionKey)
                .map(selectionRef -> mask(selectionRef, position))
                .orElse(0L);
    }

    private static long mask(CanonicalSelectionRef selectionRef, int position) {
        if (selectionRef == null) {
            return 0L;
        }
        return switch (position) {
            case 1 -> selectionRef.selectionMask1();
            case 2 -> selectionRef.selectionMask2();
            case 3 -> selectionRef.selectionMask3();
            case 4 -> selectionRef.selectionMask4();
            default -> 0L;
        };
    }
}
