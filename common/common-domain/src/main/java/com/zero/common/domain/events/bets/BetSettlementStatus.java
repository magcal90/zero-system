package com.zero.common.domain.events.bets;

/**
 * Outcome categories for bet settlement events.
 */
public enum BetSettlementStatus {
    WON,
    LOST,
    REFUNDED,
    PARTIAL
}
