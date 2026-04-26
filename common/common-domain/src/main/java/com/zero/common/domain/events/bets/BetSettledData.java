package com.zero.common.domain.events.bets;

import com.zero.common.domain.bets.CanonicalSelectionRef;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Event payload describing the settlement outcome for a bet.
 */
public record BetSettledData(String betId,
                             String ticketId,
                             String accountId,
                             String poolId,
                             String settlementId,
                             String selectionKey,
                             long selectionMask1,
                             long selectionMask2,
                             long selectionMask3,
                             long selectionMask4,
                             BetSettlementStatus status,
                             BigDecimal payoutAmount,
                             BigDecimal refundAmount,
                             String currency,
                             Instant settledAt) {

    public BetSettledData {
        Objects.requireNonNull(betId, "betId");
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(status, "status");
        if (payoutAmount != null && payoutAmount.signum() < 0) {
            throw new IllegalArgumentException("payoutAmount must be >= 0 when provided");
        }
        if (refundAmount != null && refundAmount.signum() < 0) {
            throw new IllegalArgumentException("refundAmount must be >= 0 when provided");
        }
        if (currency != null && currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code when provided");
        }
        selectionKey = selectionKey == null || selectionKey.isBlank() ? null : selectionKey.trim().toUpperCase(java.util.Locale.ROOT);
    }

    public BetSettledData(String betId,
                          String ticketId,
                          String accountId,
                          String poolId,
                          String settlementId,
                          String selectionKey,
                          BetSettlementStatus status,
                          BigDecimal payoutAmount,
                          BigDecimal refundAmount,
                          String currency,
                          Instant settledAt) {
        this(betId, ticketId, accountId, poolId, settlementId, selectionKey,
                mask(selectionKey, 1), mask(selectionKey, 2), mask(selectionKey, 3), mask(selectionKey, 4),
                status, payoutAmount, refundAmount, currency, settledAt);
    }

    public BetSettledData(String betId,
                          String ticketId,
                          String accountId,
                          String poolId,
                          String settlementId,
                          BetSettlementStatus status,
                          BigDecimal payoutAmount,
                          BigDecimal refundAmount,
                          String currency,
                          Instant settledAt) {
        this(betId, ticketId, accountId, poolId, settlementId, null, status, payoutAmount, refundAmount, currency, settledAt);
    }

    public static BetSettledData withSelectionRef(String betId,
                                                  String ticketId,
                                                  String accountId,
                                                  String poolId,
                                                  String settlementId,
                                                  String selectionKey,
                                                  CanonicalSelectionRef selectionRef,
                                                  BetSettlementStatus status,
                                                  BigDecimal payoutAmount,
                                                  BigDecimal refundAmount,
                                                  String currency,
                                                  Instant settledAt) {
        return new BetSettledData(
                betId,
                ticketId,
                accountId,
                poolId,
                settlementId,
                selectionKey,
                mask(selectionRef, 1),
                mask(selectionRef, 2),
                mask(selectionRef, 3),
                mask(selectionRef, 4),
                status,
                payoutAmount,
                refundAmount,
                currency,
                settledAt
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
