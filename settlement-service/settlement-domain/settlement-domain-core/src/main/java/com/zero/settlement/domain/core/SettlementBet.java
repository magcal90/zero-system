package com.zero.settlement.domain.core;

import com.zero.common.domain.bets.CanonicalSelectionRef;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Snapshot of a bet awaiting settlement.
 */
public record SettlementBet(String betId,
                            String ticketId,
                            String accountId,
                            String correlationId,
                            String poolId,
                            int selectionIndex,
                            String selectionKey,
                            CanonicalSelectionRef selectionRef,
                            BigDecimal stake,
                            String currency,
                            String payoutChannel,
                            String bettorFinality,
                            boolean rollBet,
                            Integer legNumber,
                            Integer totalLegs) {

    public SettlementBet {
        Objects.requireNonNull(betId, "betId");
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(stake, "stake");
        if (stake.signum() < 0) {
            throw new IllegalArgumentException("stake must be >= 0");
        }
        if (currency != null && currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code when provided");
        }
        if (legNumber != null && legNumber < 1) {
            throw new IllegalArgumentException("legNumber must be >= 1 when provided");
        }
        if (totalLegs != null && totalLegs < 1) {
            throw new IllegalArgumentException("totalLegs must be >= 1 when provided");
        }
        if (legNumber != null && totalLegs != null && legNumber > totalLegs) {
            throw new IllegalArgumentException("legNumber must be <= totalLegs when both are provided");
        }
        selectionKey = selectionKey == null || selectionKey.isBlank() ? null : selectionKey.trim().toUpperCase(java.util.Locale.ROOT);
        selectionRef = selectionRef != null
                ? selectionRef
                : CanonicalSelectionRef.fromSelectionKey(selectionKey).orElse(null);
    }

    public SettlementBet(String betId,
                         String ticketId,
                         String accountId,
                         String correlationId,
                         String poolId,
                         int selectionIndex,
                         String selectionKey,
                         BigDecimal stake,
                         String currency,
                         String payoutChannel,
                         String bettorFinality,
                         boolean rollBet,
                         Integer legNumber,
                         Integer totalLegs) {
        this(betId, ticketId, accountId, correlationId, poolId, selectionIndex, selectionKey, null, stake, currency,
                payoutChannel, bettorFinality, rollBet, legNumber, totalLegs);
    }

    public SettlementBet(String betId,
                         String ticketId,
                         String accountId,
                         String correlationId,
                         String poolId,
                         int selectionIndex,
                         BigDecimal stake,
                         String currency,
                         String payoutChannel,
                         String bettorFinality,
                         boolean rollBet,
                         Integer legNumber,
                         Integer totalLegs) {
        this(betId, ticketId, accountId, correlationId, poolId, selectionIndex, null, stake, currency,
                payoutChannel, bettorFinality, rollBet, legNumber, totalLegs);
    }
}
