package com.zero.common.domain.events.bets;

import com.zero.common.domain.bets.CanonicalSelectionRef;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Event payload emitted when a bet has been accepted into a tote pool.
 */
public record BetRegisteredData(String betId,
                                 String ticketId,
                                 String poolId,
                                 String accountId,
                                 BigDecimal stake,
                                 int selectionIndex,
                                 String selectionKey,
                                 long selectionMask1,
                                 long selectionMask2,
                                 long selectionMask3,
                                 long selectionMask4,
                                 BigDecimal poolTotal,
                                 BigDecimal selectionTotal,
                                 String currency,
                                 Instant registeredAt) {

    public BetRegisteredData {
        Objects.requireNonNull(betId, "betId");
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(poolTotal, "poolTotal");
        Objects.requireNonNull(selectionTotal, "selectionTotal");
        Objects.requireNonNull(registeredAt, "registeredAt");
        if (selectionIndex < 0) {
            throw new IllegalArgumentException("selectionIndex must be non-negative");
        }
        selectionKey = selectionKey == null || selectionKey.isBlank() ? null : selectionKey.trim().toUpperCase(java.util.Locale.ROOT);
    }

    public BetRegisteredData(String betId,
                             String ticketId,
                             String poolId,
                             String accountId,
                             BigDecimal stake,
                             int selectionIndex,
                             String selectionKey,
                             BigDecimal poolTotal,
                             BigDecimal selectionTotal,
                             String currency,
                             Instant registeredAt) {
        this(betId, ticketId, poolId, accountId, stake, selectionIndex, selectionKey,
                mask(selectionKey, 1), mask(selectionKey, 2), mask(selectionKey, 3), mask(selectionKey, 4),
                poolTotal, selectionTotal, currency, registeredAt);
    }

    public BetRegisteredData(String betId,
                             String ticketId,
                             String poolId,
                             String accountId,
                             BigDecimal stake,
                             int selectionIndex,
                             BigDecimal poolTotal,
                             BigDecimal selectionTotal,
                             String currency,
                             Instant registeredAt) {
        this(betId, ticketId, poolId, accountId, stake, selectionIndex, null, poolTotal, selectionTotal, currency, registeredAt);
    }

    public static BetRegisteredData withSelectionRef(String betId,
                                                     String ticketId,
                                                     String poolId,
                                                     String accountId,
                                                     BigDecimal stake,
                                                     int selectionIndex,
                                                     String selectionKey,
                                                     CanonicalSelectionRef selectionRef,
                                                     BigDecimal poolTotal,
                                                     BigDecimal selectionTotal,
                                                     String currency,
                                                     Instant registeredAt) {
        return new BetRegisteredData(
                betId,
                ticketId,
                poolId,
                accountId,
                stake,
                selectionIndex,
                selectionKey,
                mask(selectionRef, 1),
                mask(selectionRef, 2),
                mask(selectionRef, 3),
                mask(selectionRef, 4),
                poolTotal,
                selectionTotal,
                currency,
                registeredAt
        );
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
