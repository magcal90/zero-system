package com.zero.common.domain.events.bets;

/**
 * Enumeration of rejection causes for bet events.
 */
public enum BetRejectedReason {
    INVALID_SELECTION,
    INSUFFICIENT_FUNDS,
    POOL_CLOSED,
    LIMIT_EXCEEDED,
    SYSTEM_ERROR
}
