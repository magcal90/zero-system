package com.zero.common.domain.events.bets;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Confirmation payload when a bet transitions to accepted state.
 */
public record BetAcceptedData(String betId,
                              String accountId,
                              String poolId,
                              BigDecimal totalStake,
                              Instant acceptedAt) {
}
