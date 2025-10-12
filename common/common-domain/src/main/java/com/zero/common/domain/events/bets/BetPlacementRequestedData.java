package com.zero.common.domain.events.bets;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Payload for bet placement requests emitted prior to validation.
 */
public record BetPlacementRequestedData(String betId,
                                        String accountId,
                                        String poolId,
                                        BigDecimal totalStake,
                                        Instant requestedAt) {
}
