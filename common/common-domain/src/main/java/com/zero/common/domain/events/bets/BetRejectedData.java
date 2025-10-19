package com.zero.common.domain.events.bets;

import java.time.Instant;

/**
 * Event payload for rejected bets including reason codes.
 */
public record BetRejectedData(String betId,
                              String ticketId,
                              String accountId,
                              String poolId,
                              BetRejectedReason reason,
                              String description,
                              Instant rejectedAt) {
}
