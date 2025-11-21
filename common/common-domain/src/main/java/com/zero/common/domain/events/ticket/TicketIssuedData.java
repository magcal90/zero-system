package com.zero.common.domain.events.ticket;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Event payload emitted whenever a wagering ticket is successfully issued.
 * Downstream services (Settlement, Event Info) rely on this to build projections.
 */
public record TicketIssuedData(
        String ticketId,
        String accountId,
        String channel,
        String currency,
        BigDecimal totalStake,
        Instant issuedAt,
        int acceptedCount,
        int rejectedCount,
        List<TicketBet> bets) {

    public TicketIssuedData {
        if (ticketId == null || ticketId.isBlank()) {
            throw new IllegalArgumentException("ticketId must be provided");
        }
        if (accountId == null || accountId.isBlank()) {
            throw new IllegalArgumentException("accountId must be provided");
        }
        if (channel == null || channel.isBlank()) {
            throw new IllegalArgumentException("channel must be provided");
        }
        if (currency == null || currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code");
        }
        Objects.requireNonNull(totalStake, "totalStake");
        if (totalStake.signum() <= 0) {
            throw new IllegalArgumentException("totalStake must be positive");
        }
        issuedAt = Objects.requireNonNull(issuedAt, "issuedAt");
        if (acceptedCount < 0 || rejectedCount < 0) {
            throw new IllegalArgumentException("accepted/rejected counts must be >= 0");
        }
        bets = List.copyOf(Objects.requireNonNull(bets, "bets"));
        if (acceptedCount > 0 && bets.isEmpty()) {
            throw new IllegalArgumentException("bets must be provided when acceptedCount > 0");
        }
    }

    /**
     * Ticket-level detail describing each accepted bet embedded in the ticket-issued event.
     */
    public record TicketBet(
            String betId,
            String poolId,
            BetPoolType product,
            BigDecimal betUnit,
            BigDecimal baseStake,
            int combinationsCount,
            BigDecimal totalStake,
            List<BetSelection> selections,
            Instant acceptedAt) {

        public TicketBet {
            if (betId == null || betId.isBlank()) {
                throw new IllegalArgumentException("betId must be provided");
            }
            if (poolId == null || poolId.isBlank()) {
                throw new IllegalArgumentException("poolId must be provided");
            }
            Objects.requireNonNull(product, "product");
            betUnit = requirePositive(betUnit, "betUnit");
            baseStake = requirePositive(baseStake, "baseStake");
            totalStake = requirePositive(totalStake, "totalStake");
            if (combinationsCount < 1) {
                throw new IllegalArgumentException("combinationsCount must be >= 1");
            }
            selections = List.copyOf(Objects.requireNonNull(selections, "selections"));
            if (selections.isEmpty()) {
                throw new IllegalArgumentException("selections must contain at least one entry");
            }
            acceptedAt = Objects.requireNonNull(acceptedAt, "acceptedAt");
        }

        private static BigDecimal requirePositive(BigDecimal value, String fieldName) {
            Objects.requireNonNull(value, fieldName);
            if (value.signum() <= 0) {
                throw new IllegalArgumentException(fieldName + " must be positive");
            }
            return value;
        }
    }
}
