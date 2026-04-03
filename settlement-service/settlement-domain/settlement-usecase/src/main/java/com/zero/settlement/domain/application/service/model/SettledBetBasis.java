package com.zero.settlement.domain.application.service.model;

import java.math.BigDecimal;

/**
 * Persisted per-bet settlement basis for a specific dividend version.
 */
public record SettledBetBasis(String betId,
                              String ticketId,
                              String accountId,
                              String payoutChannel,
                              String bettorFinality,
                              String poolId,
                              String raceId,
                              int selectionIndex,
                              BigDecimal stake,
                              BigDecimal payout,
                              BigDecimal refund,
                              String currency,
                              int resultVersion,
                              int dividendVersion,
                              int previousDividendVersion) {
}
