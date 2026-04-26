package com.zero.common.domain.events.bets;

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
                          BetSettlementStatus status,
                          BigDecimal payoutAmount,
                          BigDecimal refundAmount,
                          String currency,
                          Instant settledAt) {
        this(betId, ticketId, accountId, poolId, settlementId, null, status, payoutAmount, refundAmount, currency, settledAt);
    }
}
